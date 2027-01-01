package edu.university.scholarship.config;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// DAO (Data Access Object) pattern: keeps the SQL for students, results, scholarship rules,
// batches, and result periods in one place.
//
// Problems that staff can fix (for example a record that is in use) are reported with
// RecordConflictException. Database failures are reported with SQLException.
public final class ScholarshipRecordsDao {

    // A group of SQL statements that must all succeed or all be undone.
    private interface Work {
        void run(Connection connection) throws SQLException;
    }

    // The same, but for work that creates a record and returns its new ID.
    private interface InsertWork {
        long run(Connection connection) throws SQLException;
    }

    // ---------- Students ----------

    public List<Map<String, String>> findStudents(String search) throws SQLException {
        return query("SELECT s.student_id, s.full_name, s.email, s.batch_id, b.batch_name "
                + "FROM students s JOIN batches b ON b.batch_id = s.batch_id "
                + "WHERE s.student_id LIKE ? OR s.full_name LIKE ? "
                + "ORDER BY s.student_id", contains(search), contains(search));
    }

    public Map<String, String> findStudent(String studentId) throws SQLException {
        return first(query("SELECT student_id, full_name, email, batch_id FROM students WHERE student_id = ?",
                studentId));
    }

    // Saves a NEW student and their first GPA result together in a single transaction.
    // A student ID that is already used is rejected, so an existing student is never overwritten.
    public void addStudentResult(String studentId, long batchId, String fullName, String email,
            String periodCode, BigDecimal gpa) throws SQLException {
        inTransaction(connection -> {
            requireBatch(connection, batchId);
            requireImportedPeriod(connection, periodCode);
            if (exists(connection, "SELECT 1 FROM students WHERE student_id = ?", studentId)) {
                throw new RecordConflictException("Student ID " + studentId
                        + " is already used. Edit that student, or add another result on the Results tab.");
            }
            update(connection, "INSERT INTO students (student_id, batch_id, full_name, email) VALUES (?, ?, ?, ?)",
                    studentId, batchId, fullName, email);
            update(connection, "INSERT INTO student_results (student_id, period_code, gpa) VALUES (?, ?, ?)",
                    studentId, periodCode, gpa);
        });
    }

    public void updateStudent(String studentId, long batchId, String fullName, String email) throws SQLException {
        inTransaction(connection -> {
            requireBatch(connection, batchId);
            // Moving a student to another batch would make a list that is under review wrong.
            boolean batchChanges = exists(connection,
                    "SELECT 1 FROM students WHERE student_id = ? AND batch_id <> ?", studentId, batchId);
            if (batchChanges) {
                requireNotUnderReview(connection, studentId, null);
            }
            int rows = update(connection,
                    "UPDATE students SET batch_id = ?, full_name = ?, email = ? WHERE student_id = ?",
                    batchId, fullName, email, studentId);
            requireFound(rows, "student");
        });
    }

    // Deletes a student and their results. Released results and awards are history, so they are kept.
    public void deleteStudent(String studentId) throws SQLException {
        inTransaction(connection -> {
            requireNotUnderReview(connection, studentId, null);
            boolean hasHistory = exists(connection,
                    "SELECT 1 FROM student_results sr JOIN result_periods p ON p.period_code = sr.period_code "
                            + "WHERE sr.student_id = ? AND p.status = 'RELEASED'", studentId)
                    || exists(connection, "SELECT 1 FROM candidates WHERE student_id = ?", studentId);
            if (hasHistory) {
                throw new RecordConflictException("Student " + studentId
                        + " has released results, so the record must be kept.");
            }
            update(connection, "DELETE FROM student_results WHERE student_id = ?", studentId);
            requireFound(update(connection, "DELETE FROM students WHERE student_id = ?", studentId), "student");
        });
    }

    // ---------- One student (the student search page) ----------

    public Map<String, String> findStudentDetails(String studentId) throws SQLException {
        return first(query("SELECT s.student_id, s.full_name, s.email, b.batch_name, b.program_name "
                + "FROM students s JOIN batches b ON b.batch_id = s.batch_id "
                + "WHERE s.student_id = ?", studentId));
    }

    public List<Map<String, String>> findResultsOfStudent(String studentId) throws SQLException {
        return query("SELECT sr.period_code, sr.gpa, p.status AS period_status "
                + "FROM student_results sr JOIN result_periods p ON p.period_code = sr.period_code "
                + "WHERE sr.student_id = ? ORDER BY p.imported_at DESC, sr.period_code DESC", studentId);
    }

    // Every ranked list the student was on, with the decision, payment check, and emails.
    // LEFT JOIN keeps the row when there is no check or email yet.
    public List<Map<String, String>> findAwardsOfStudent(String studentId) throws SQLException {
        return query("SELECT r.run_id, r.period_code, c.batch_rank, c.decision, pc.status AS check_status, "
                + "aw.status AS award_email_status, cc.status AS collection_email_status "
                + "FROM candidates c JOIN selection_runs r ON r.run_id = c.run_id "
                + "LEFT JOIN payment_checks pc ON pc.candidate_id = c.candidate_id "
                + "LEFT JOIN email_logs aw ON aw.candidate_id = c.candidate_id AND aw.email_type = 'AWARD' "
                + "LEFT JOIN email_logs cc ON cc.candidate_id = c.candidate_id "
                + "AND cc.email_type = 'CHECK_COLLECTION' "
                + "WHERE c.student_id = ? ORDER BY r.run_id DESC", studentId);
    }

    // ---------- Results ----------

    public List<Map<String, String>> findResults(String search) throws SQLException {
        return query("SELECT sr.result_id, sr.student_id, s.full_name, b.batch_name, sr.period_code, "
                + "sr.gpa, p.status AS period_status "
                + "FROM student_results sr "
                + "JOIN students s ON s.student_id = sr.student_id "
                + "JOIN batches b ON b.batch_id = s.batch_id "
                + "JOIN result_periods p ON p.period_code = sr.period_code "
                + "WHERE sr.student_id LIKE ? OR s.full_name LIKE ? "
                + "ORDER BY sr.period_code DESC, sr.student_id", contains(search), contains(search));
    }

    public Map<String, String> findResult(long resultId) throws SQLException {
        return first(query("SELECT result_id, student_id, period_code, gpa FROM student_results "
                + "WHERE result_id = ?", resultId));
    }

    // Adds a result for a student who is already on record, for example a second semester.
    public long addResult(String studentId, String periodCode, BigDecimal gpa) throws SQLException {
        return insertInTransaction(connection -> {
            requireImportedPeriod(connection, periodCode);
            if (!exists(connection, "SELECT 1 FROM students WHERE student_id = ?", studentId)) {
                throw new RecordConflictException("Student ID " + studentId
                        + " was not found. Add the student on the Students tab first.");
            }
            return insert(connection, "INSERT INTO student_results (student_id, period_code, gpa) VALUES (?, ?, ?)",
                    studentId, periodCode, gpa);
        });
    }

    public void updateResult(long resultId, BigDecimal gpa) throws SQLException {
        inTransaction(connection -> {
            requireEditableResult(connection, resultId);
            update(connection, "UPDATE student_results SET gpa = ? WHERE result_id = ?", gpa, resultId);
        });
    }

    public void deleteResult(long resultId) throws SQLException {
        inTransaction(connection -> {
            requireEditableResult(connection, resultId);
            update(connection, "DELETE FROM student_results WHERE result_id = ?", resultId);
        });
    }

    // ---------- Scholarship rules ----------

    public List<Map<String, String>> findRules() throws SQLException {
        return query("SELECT r.rule_id, b.batch_name, b.program_name, r.period_code, r.slots_per_batch, "
                + "r.minimum_gpa, p.status AS period_status "
                + "FROM scholarship_rules r "
                + "JOIN batches b ON b.batch_id = r.batch_id "
                + "JOIN result_periods p ON p.period_code = r.period_code "
                + "ORDER BY r.period_code DESC, b.batch_name");
    }

    public Map<String, String> findRule(long ruleId) throws SQLException {
        return first(query("SELECT rule_id, batch_id, period_code, slots_per_batch, minimum_gpa "
                + "FROM scholarship_rules WHERE rule_id = ?", ruleId));
    }

    public long addRule(long batchId, String periodCode, int slots, BigDecimal minimumGpa) throws SQLException {
        return insertInTransaction(connection -> {
            requireBatch(connection, batchId);
            requireImportedPeriod(connection, periodCode);
            return insert(connection, "INSERT INTO scholarship_rules "
                    + "(batch_id, period_code, slots_per_batch, minimum_gpa) VALUES (?, ?, ?, ?)",
                    batchId, periodCode, slots, minimumGpa);
        });
    }

    public void updateRule(long ruleId, int slots, BigDecimal minimumGpa) throws SQLException {
        inTransaction(connection -> {
            requireEditableRule(connection, ruleId);
            update(connection, "UPDATE scholarship_rules SET slots_per_batch = ?, minimum_gpa = ? WHERE rule_id = ?",
                    slots, minimumGpa, ruleId);
        });
    }

    public void deleteRule(long ruleId) throws SQLException {
        inTransaction(connection -> {
            requireEditableRule(connection, ruleId);
            update(connection, "DELETE FROM scholarship_rules WHERE rule_id = ?", ruleId);
        });
    }

    // ---------- Batches ----------

    public List<Map<String, String>> findBatches() throws SQLException {
        return query("SELECT b.batch_id, b.batch_name, b.program_name, "
                + "(SELECT COUNT(*) FROM students s WHERE s.batch_id = b.batch_id) AS student_count "
                + "FROM batches b ORDER BY b.batch_name");
    }

    public Map<String, String> findBatch(long batchId) throws SQLException {
        return first(query("SELECT batch_id, batch_name, program_name FROM batches WHERE batch_id = ?", batchId));
    }

    public long addBatch(String batchName, String programName) throws SQLException {
        return insertInTransaction(connection -> insert(connection,
                "INSERT INTO batches (batch_name, program_name) VALUES (?, ?)", batchName, programName));
    }

    public void updateBatch(long batchId, String batchName, String programName) throws SQLException {
        inTransaction(connection -> requireFound(update(connection,
                "UPDATE batches SET batch_name = ?, program_name = ? WHERE batch_id = ?",
                batchName, programName, batchId), "batch"));
    }

    // A foreign key stops the database from deleting a batch that still has students or rules.
    public void deleteBatch(long batchId) throws SQLException {
        inTransaction(connection -> requireFound(
                update(connection, "DELETE FROM batches WHERE batch_id = ?", batchId), "batch"));
    }

    // ---------- Result periods ----------

    public List<Map<String, String>> findPeriods() throws SQLException {
        return query("SELECT p.period_code, p.status, "
                + "(SELECT COUNT(*) FROM student_results r WHERE r.period_code = p.period_code) AS result_count "
                + "FROM result_periods p ORDER BY p.period_code DESC");
    }

    public Map<String, String> findPeriod(String periodCode) throws SQLException {
        return first(query("SELECT period_code, status FROM result_periods WHERE period_code = ?", periodCode));
    }

    public void addPeriod(String periodCode) throws SQLException {
        inTransaction(connection -> update(connection,
                "INSERT INTO result_periods (period_code, status) VALUES (?, 'IMPORTED')", periodCode));
    }

    public void renamePeriod(String oldCode, String newCode) throws SQLException {
        inTransaction(connection -> {
            requireImportedPeriod(connection, oldCode);
            update(connection, "UPDATE result_periods SET period_code = ? WHERE period_code = ?", newCode, oldCode);
        });
    }

    public void deletePeriod(String periodCode) throws SQLException {
        inTransaction(connection -> {
            requireImportedPeriod(connection, periodCode);
            update(connection, "DELETE FROM result_periods WHERE period_code = ?", periodCode);
        });
    }

    // ---------- Checks shared by the methods above ----------

    private void requireBatch(Connection connection, long batchId) throws SQLException {
        if (!exists(connection, "SELECT 1 FROM batches WHERE batch_id = ?", batchId)) {
            throw new RecordConflictException("The selected batch does not exist.");
        }
    }

    // FOR UPDATE locks the period, so it cannot be released while its records are being changed.
    private void requireImportedPeriod(Connection connection, String periodCode) throws SQLException {
        if (!exists(connection, "SELECT 1 FROM result_periods WHERE period_code = ? AND status = 'IMPORTED' FOR UPDATE",
                periodCode)) {
            throw new RecordConflictException("Result period " + periodCode
                    + " is released or does not exist, so its records cannot be changed.");
        }
    }

    private void requireEditableResult(Connection connection, long resultId) throws SQLException {
        Map<String, String> result = first(query(connection,
                "SELECT student_id, period_code FROM student_results WHERE result_id = ?", resultId));
        requireFound(result == null ? 0 : 1, "result");
        requireImportedPeriod(connection, result.get("period_code"));
        requireNotUnderReview(connection, result.get("student_id"), result.get("period_code"));
    }

    private void requireEditableRule(Connection connection, long ruleId) throws SQLException {
        Map<String, String> rule = first(query(connection,
                "SELECT period_code FROM scholarship_rules WHERE rule_id = ?", ruleId));
        requireFound(rule == null ? 0 : 1, "scholarship rule");
        requireImportedPeriod(connection, rule.get("period_code"));
    }

    // Stops changes to a student who is on a ranked list that staff have not confirmed yet.
    // Pass null as the period to check every period.
    private void requireNotUnderReview(Connection connection, String studentId, String periodCode)
            throws SQLException {
        Map<String, String> run = first(query(connection,
                "SELECT r.run_id FROM candidates c JOIN selection_runs r ON r.run_id = c.run_id "
                        + "WHERE c.student_id = ? AND r.status = 'REVIEW_PENDING' "
                        + "AND (? IS NULL OR r.period_code = ?) ORDER BY r.run_id LIMIT 1",
                studentId, periodCode, periodCode));
        if (run != null) {
            throw new RecordConflictException("Student " + studentId + " is on the ranked list in run #"
                    + run.get("run_id") + ". Discard that run first, then rank again after the change.");
        }
    }

    private void requireFound(int rows, String recordName) {
        if (rows == 0) {
            throw new RecordConflictException("That " + recordName + " no longer exists.");
        }
    }

    // ---------- Small JDBC helpers ----------

    private void inTransaction(Work work) throws SQLException {
        insertInTransaction(connection -> {
            work.run(connection);
            return 0;
        });
    }

    private long insertInTransaction(InsertWork work) throws SQLException {
        try (Connection connection = Db.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long id = work.run(connection);
                connection.commit();
                return id;
            } catch (SQLException | RuntimeException ex) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    ex.addSuppressed(rollbackError);
                }
                throw ex;
            }
        }
    }

    private List<Map<String, String>> query(String sql, Object... values) throws SQLException {
        try (Connection connection = Db.getConnection()) {
            return query(connection, sql, values);
        }
    }

    // Returns each row as a map of column name to text, which JSP reads as ${row.column_name}.
    private List<Map<String, String>> query(Connection connection, String sql, Object... values)
            throws SQLException {
        List<Map<String, String>> rows = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            try (ResultSet result = statement.executeQuery()) {
                ResultSetMetaData columns = result.getMetaData();
                while (result.next()) {
                    Map<String, String> row = new LinkedHashMap<>();
                    for (int i = 1; i <= columns.getColumnCount(); i++) {
                        row.put(columns.getColumnLabel(i), result.getString(i));
                    }
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    private int update(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            return statement.executeUpdate();
        }
    }

    // Runs an INSERT and returns the ID that the database generated.
    private long insert(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, values);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private boolean exists(Connection connection, String sql, Object... values) throws SQLException {
        return !query(connection, sql, values).isEmpty();
    }

    // PreparedStatement parameters keep user input out of the SQL text (prevents SQL injection).
    private void bind(PreparedStatement statement, Object... values) throws SQLException {
        for (int i = 0; i < values.length; i++) {
            statement.setObject(i + 1, values[i]);
        }
    }

    private Map<String, String> first(List<Map<String, String>> rows) {
        return rows.isEmpty() ? null : rows.get(0);
    }

    // Builds a LIKE pattern. Any % or _ typed by the user is treated as normal text.
    private String contains(String search) {
        return "%" + search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
