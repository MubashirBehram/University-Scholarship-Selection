package edu.university.scholarship.web;

import edu.university.scholarship.config.Db;
import edu.university.scholarship.workflow.ScholarshipSelectionFacade;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;

// Displays a selection run (/staff/candidates?runId=...) and lets staff confirm final awards.
@WebServlet("/staff/candidates")
public class CandidateReviewServlet extends HttpServlet {
    private ScholarshipSelectionFacade facade;

    @Override
    public void init() {
        // Emails are sent on the background thread created by RankingExecutorListener.
        facade = new ScholarshipSelectionFacade(
                (Executor) getServletContext().getAttribute(RankingExecutorListener.EMAIL_EXECUTOR_ATTRIBUTE));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. Read and check the runId query parameter.
        long runId = parseRunId(Web.parameter(request, "runId"));
        if (runId < 1) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "A valid selection run is required.");
            return;
        }

        // 2. Load the run status, ranked candidates, and any missing-rule exceptions.
        try (Connection connection = Db.getConnection()) {
            String runStatus = findRunStatus(connection, runId);
            if (runStatus == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "The selection run was not found.");
                return;
            }
            request.setAttribute("runId", runId);
            request.setAttribute("runStatus", runStatus);
            request.setAttribute("candidates", findCandidates(connection, runId));
            request.setAttribute("exceptions", findExceptions(connection, runId));
        } catch (Exception ex) {
            throw new ServletException("Unable to load the candidate review. Check the database.", ex);
        }

        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/staff/candidates.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }

        long runId = parseRunId(Web.parameter(request, "runId"));
        long staffId = Web.staffId(request);
        if (runId < 1 || staffId < 1) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "A valid selection run is required.");
            return;
        }

        // Collect all candidate IDs whose checkbox was ticked on candidates.jsp.
        Set<Long> selectedIds = new HashSet<>();
        String[] checkedValues = request.getParameterValues("selectedCandidateId");
        if (checkedValues != null) {
            for (String value : checkedValues) {
                long id = parseRunId(value);
                if (id > 0) {
                    selectedIds.add(id);
                }
            }
        }

        try {
            if ("discard".equals(Web.parameter(request, "action"))) {
                facade.discardRun(runId);
                Web.flash(request, "success", "Run #" + runId + " was discarded.");
                response.sendRedirect(request.getContextPath() + "/staff/dashboard");
                return;
            }
            facade.confirmSelectionRun(runId, staffId, selectedIds);
            Web.flash(request, "success",
                    "Awards confirmed, result period released, and payment checks queued. Award emails are being sent in the background.");
        } catch (IllegalArgumentException ex) {
            Web.flash(request, "error", ex.getMessage());
        } catch (Exception ex) {
            throw new ServletException("Unable to update the selection run.", ex);
        }

        response.sendRedirect(request.getContextPath() + "/staff/candidates?runId=" + runId);
    }

    private long parseRunId(String value) {
        try {
            long id = Long.parseLong(value);
            return id > 0 ? id : -1L;
        } catch (NumberFormatException ex) {
            return -1L;
        }
    }

    private String findRunStatus(Connection connection, long runId) throws Exception {
        String sql = "SELECT status FROM selection_runs WHERE run_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, runId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getString("status");
                }
                return null;
            }
        }
    }

    private List<Map<String, Object>> findCandidates(Connection connection, long runId) throws Exception {
        List<Map<String, Object>> candidates = new ArrayList<>();
        String sql = "SELECT c.candidate_id, b.batch_name, c.batch_rank, s.full_name, c.student_id, "
                + "sr.gpa, c.tie_at_cutoff, c.proposed, c.decision "
                + "FROM candidates c "
                + "JOIN selection_runs r ON r.run_id = c.run_id "
                + "JOIN students s ON s.student_id = c.student_id "
                + "JOIN batches b ON b.batch_id = c.batch_id "
                + "JOIN student_results sr ON sr.student_id = c.student_id AND sr.period_code = r.period_code "
                + "WHERE c.run_id = ? ORDER BY b.batch_name, c.batch_rank";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, runId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Map<String, Object> candidate = new LinkedHashMap<>();
                    candidate.put("candidate_id", result.getLong("candidate_id"));
                    candidate.put("batch_name", result.getString("batch_name"));
                    candidate.put("batch_rank", result.getInt("batch_rank"));
                    candidate.put("full_name", result.getString("full_name"));
                    candidate.put("student_id", result.getString("student_id"));
                    candidate.put("gpa", result.getBigDecimal("gpa"));
                    candidate.put("tie_at_cutoff", result.getBoolean("tie_at_cutoff"));
                    candidate.put("proposed", result.getBoolean("proposed"));
                    candidate.put("decision", result.getString("decision"));
                    candidates.add(candidate);
                }
            }
        }
        return candidates;
    }

    private List<String> findExceptions(Connection connection, long runId) throws Exception {
        List<String> exceptions = new ArrayList<>();
        String sql = "SELECT reason FROM selection_exceptions WHERE run_id = ? ORDER BY exception_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, runId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    exceptions.add(result.getString("reason"));
                }
            }
        }
        return exceptions;
    }
}
