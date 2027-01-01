package edu.university.scholarship.web;

import edu.university.scholarship.config.Db;
import edu.university.scholarship.workflow.RankedStudent;
import edu.university.scholarship.workflow.ScholarshipSelectionStrategy;
import edu.university.scholarship.workflow.TopNPerBatchStrategy;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.regex.Pattern;

// Ranks students for a result period (/staff/ranking) using one background thread per batch.
@WebServlet("/staff/ranking")
public class CandidateRankingServlet extends HttpServlet {
    private static final Pattern PERIOD_CODE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,31}");

    // Strategy pattern: swap this class if you want a different ranking rule.
    private final ScholarshipSelectionStrategy strategy = new TopNPerBatchStrategy();

    // Holds the scholarship rule (slots + minimum GPA) for one batch.
    private static final class BatchRule {
        final int slots;
        final BigDecimal minimumGpa;

        BatchRule(int slots, BigDecimal minimumGpa) {
            this.slots = slots;
            this.minimumGpa = minimumGpa;
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. Check CSRF token, period code, and logged-in staff user.
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }
        String periodCode = Web.parameter(request, "period");
        if (!PERIOD_CODE.matcher(periodCode).matches()) {
            Web.flash(request, "error", "Choose a valid result period before ranking candidates.");
            response.sendRedirect(request.getContextPath() + "/staff/dashboard");
            return;
        }
        long staffId = Web.staffId(request);
        if (staffId < 1) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        // 2. Get the shared thread pool created by RankingExecutorListener when Tomcat started.
        Object executorAttribute = getServletContext().getAttribute(RankingExecutorListener.EXECUTOR_ATTRIBUTE);
        if (!(executorAttribute instanceof ExecutorService executor)) {
            throw new ServletException("The candidate-ranking service is not available.");
        }

        // 3. Rank batches in parallel, save the run to MariaDB, and open the review page.
        try {
            long runId = generateRun(periodCode, staffId, executor);
            response.sendRedirect(request.getContextPath() + "/staff/candidates?runId=" + runId);
        } catch (IllegalArgumentException ex) {
            Web.flash(request, "error", ex.getMessage());
            response.sendRedirect(request.getContextPath() + "/staff/dashboard");
        } catch (Exception ex) {
            throw new ServletException("Unable to rank candidates. Check the result data and scholarship rules.", ex);
        }
    }

    private long generateRun(String periodCode, long staffId, ExecutorService executor) throws Exception {
        try (Connection connection = Db.getConnection()) {
            connection.setAutoCommit(false);
            try {
                requireImportedPeriod(connection, periodCode);

                Map<Long, BatchRule> rules = loadRules(connection, periodCode);
                if (rules.isEmpty()) {
                    throw new IllegalArgumentException("No scholarship rules are configured for " + periodCode + ".");
                }

                Map<Long, List<RankedStudent>> studentsByBatch = loadStudents(connection, periodCode);
                List<RankedStudent> ranked = rankBatchesInParallel(studentsByBatch, rules, executor);

                long runId = insertRun(connection, periodCode, staffId);
                insertCandidates(connection, runId, ranked);
                insertMissingRuleExceptions(connection, runId, periodCode, studentsByBatch, rules);

                connection.commit();
                return runId;
            } catch (Exception ex) {
                rollback(connection, ex);
                throw ex;
            }
        }
    }

    // Submits one ranking task per batch to the thread pool, then collects all results.
    private List<RankedStudent> rankBatchesInParallel(
            Map<Long, List<RankedStudent>> studentsByBatch,
            Map<Long, BatchRule> rulesByBatch,
            ExecutorService executor) throws SQLException {
        List<Future<List<RankedStudent>>> tasks = new ArrayList<>();

        for (Map.Entry<Long, List<RankedStudent>> entry : studentsByBatch.entrySet()) {
            long batchId = entry.getKey();
            List<RankedStudent> batchStudents = entry.getValue();
            BatchRule rule = rulesByBatch.get(batchId);

            if (rule != null) {
                tasks.add(executor.submit(() -> strategy.rank(batchStudents, rule.slots, rule.minimumGpa)));
            }
        }

        List<RankedStudent> allRanked = new ArrayList<>();
        try {
            for (Future<List<RankedStudent>> task : tasks) {
                allRanked.addAll(task.get());
            }
        } catch (InterruptedException ex) {
            cancelAll(tasks);
            Thread.currentThread().interrupt();
            throw new SQLException("Candidate ranking was interrupted.", ex);
        } catch (ExecutionException ex) {
            cancelAll(tasks);
            throw new SQLException("A batch could not be ranked.", ex.getCause());
        }
        return allRanked;
    }

    private void cancelAll(List<Future<List<RankedStudent>>> tasks) {
        for (Future<List<RankedStudent>> task : tasks) {
            task.cancel(true);
        }
    }

    private void requireImportedPeriod(Connection connection, String periodCode) throws SQLException {
        String sql = "SELECT status FROM result_periods WHERE period_code = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, periodCode);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("The selected result period does not exist.");
                }
                if (!"IMPORTED".equals(result.getString("status"))) {
                    throw new IllegalArgumentException("Only imported result periods can be ranked.");
                }
            }
        }
    }

    private long insertRun(Connection connection, String periodCode, long staffId) throws SQLException {
        String sql = "INSERT INTO selection_runs (period_code, created_by) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, periodCode);
            statement.setLong(2, staffId);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The database did not return a selection run ID.");
                }
                return keys.getLong(1);
            }
        }
    }

    private void insertCandidates(Connection connection, long runId, List<RankedStudent> students)
            throws SQLException {
        String sql = "INSERT INTO candidates "
                + "(run_id, student_id, batch_id, batch_rank, tie_at_cutoff, proposed) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (RankedStudent student : students) {
                statement.setLong(1, runId);
                statement.setString(2, student.studentId());
                statement.setLong(3, student.batchId());
                statement.setInt(4, student.rank());
                statement.setBoolean(5, student.tieAtCutoff());
                statement.setBoolean(6, student.proposed());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    // Records an exception row if a batch has student results in this period but no scholarship rule.
    private void insertMissingRuleExceptions(Connection connection, long runId, String periodCode,
            Map<Long, List<RankedStudent>> studentsByBatch, Map<Long, BatchRule> rules) throws SQLException {
        String sql = "INSERT INTO selection_exceptions (run_id, batch_id, reason) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            boolean hasRows = false;
            for (Map.Entry<Long, List<RankedStudent>> entry : studentsByBatch.entrySet()) {
                long batchId = entry.getKey();
                if (!rules.containsKey(batchId) && !entry.getValue().isEmpty()) {
                    String batchName = entry.getValue().get(0).batchName();
                    statement.setLong(1, runId);
                    statement.setLong(2, batchId);
                    statement.setString(3,
                            "No scholarship rule is configured for batch " + batchName + " in " + periodCode + ".");
                    statement.addBatch();
                    hasRows = true;
                }
            }
            if (hasRows) {
                statement.executeBatch();
            }
        }
    }

    private Map<Long, BatchRule> loadRules(Connection connection, String periodCode) throws SQLException {
        Map<Long, BatchRule> rules = new LinkedHashMap<>();
        String sql = "SELECT batch_id, slots_per_batch, minimum_gpa "
                + "FROM scholarship_rules WHERE period_code = ? ORDER BY batch_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, periodCode);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    long batchId = result.getLong("batch_id");
                    int slots = result.getInt("slots_per_batch");
                    BigDecimal minGpa = result.getBigDecimal("minimum_gpa");
                    rules.put(batchId, new BatchRule(slots, minGpa));
                }
            }
        }
        return rules;
    }

    private Map<Long, List<RankedStudent>> loadStudents(Connection connection, String periodCode)
            throws SQLException {
        Map<Long, List<RankedStudent>> studentsByBatch = new LinkedHashMap<>();
        String sql = "SELECT s.student_id, s.batch_id, b.batch_name, s.full_name, s.email, sr.gpa "
                + "FROM student_results sr "
                + "JOIN students s ON s.student_id = sr.student_id "
                + "JOIN batches b ON b.batch_id = s.batch_id "
                + "WHERE sr.period_code = ? AND s.active = TRUE "
                + "ORDER BY s.batch_id, sr.gpa DESC, s.student_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, periodCode);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    long batchId = result.getLong("batch_id");
                    RankedStudent student = new RankedStudent(
                            result.getString("student_id"),
                            batchId,
                            result.getString("batch_name"),
                            result.getString("full_name"),
                            result.getString("email"),
                            result.getBigDecimal("gpa"),
                            0,
                            false,
                            false);

                    List<RankedStudent> list = studentsByBatch.get(batchId);
                    if (list == null) {
                        list = new ArrayList<>();
                        studentsByBatch.put(batchId, list);
                    }
                    list.add(student);
                }
            }
        }
        return studentsByBatch;
    }

    private void rollback(Connection connection, Exception cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }
}
