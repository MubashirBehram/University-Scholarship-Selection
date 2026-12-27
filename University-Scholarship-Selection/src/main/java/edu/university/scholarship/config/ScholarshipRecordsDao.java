package edu.university.scholarship.config;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// DAO (Data Access Object) pattern: keeps SQL queries for batches, periods,
// student results, and scholarship rules in one place.
public final class ScholarshipRecordsDao {

    // Simple object for a batch dropdown option in JSP (${batch.id}, ${batch.name}).
    public static final class BatchOption {
        private final long id;
        private final String name;

        public BatchOption(long id, String name) {
            this.id = id;
            this.name = name;
        }

        public long getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }

    // Simple object for a result-period dropdown option in JSP (${period.code}, ${period.status}).
    public static final class PeriodOption {
        private final String code;
        private final String status;

        public PeriodOption(String code, String status) {
            this.code = code;
            this.status = status;
        }

        public String getCode() {
            return code;
        }

        public String getStatus() {
            return status;
        }
    }

    public List<BatchOption> findBatches() throws SQLException {
        List<BatchOption> batches = new ArrayList<>();
        String sql = "SELECT batch_id, batch_name FROM batches ORDER BY batch_name";

        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                long id = result.getLong("batch_id");
                String name = result.getString("batch_name");
                batches.add(new BatchOption(id, name));
            }
        }
        return batches;
    }

    public List<PeriodOption> findPeriods() throws SQLException {
        List<PeriodOption> periods = new ArrayList<>();
        String sql = "SELECT period_code, status FROM result_periods ORDER BY period_code DESC";

        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                String code = result.getString("period_code");
                String status = result.getString("status");
                periods.add(new PeriodOption(code, status));
            }
        }
        return periods;
    }

    // Saves a new student and their GPA result together in a single database transaction.
    public void addStudentResult(String studentId, long batchId, String fullName, String email,
            String periodCode, BigDecimal gpa) throws SQLException {
        try (Connection connection = Db.getConnection()) {
            connection.setAutoCommit(false);
            try {
                requireBatch(connection, batchId);
                requireImportedPeriod(connection, periodCode);

                // Step 1: Insert the student row, or update their info if they already exist.
                String studentSql = "INSERT INTO students (student_id, batch_id, full_name, email) "
                        + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                        + "batch_id = VALUES(batch_id), full_name = VALUES(full_name), email = VALUES(email)";
                try (PreparedStatement statement = connection.prepareStatement(studentSql)) {
                    statement.setString(1, studentId);
                    statement.setLong(2, batchId);
                    statement.setString(3, fullName);
                    statement.setString(4, email);
                    statement.executeUpdate();
                }

                // Step 2: Insert or update that student's GPA for the chosen period.
                String resultSql = "INSERT INTO student_results (student_id, period_code, gpa) VALUES (?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE gpa = VALUES(gpa)";
                try (PreparedStatement statement = connection.prepareStatement(resultSql)) {
                    statement.setString(1, studentId);
                    statement.setString(2, periodCode);
                    statement.setBigDecimal(3, gpa);
                    statement.executeUpdate();
                }

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                rollback(connection, ex);
                throw ex;
            }
        }
    }

    // Inserts a scholarship rule, or updates it if one already exists for the same batch and period.
    public void saveScholarshipRule(long batchId, String periodCode, int slots, BigDecimal minimumGpa)
            throws SQLException {
        try (Connection connection = Db.getConnection()) {
            connection.setAutoCommit(false);
            try {
                requireBatch(connection, batchId);
                requireImportedPeriod(connection, periodCode);

                String sql = "INSERT INTO scholarship_rules (batch_id, period_code, slots_per_batch, minimum_gpa) "
                        + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                        + "slots_per_batch = VALUES(slots_per_batch), minimum_gpa = VALUES(minimum_gpa)";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setLong(1, batchId);
                    statement.setString(2, periodCode);
                    statement.setInt(3, slots);
                    statement.setBigDecimal(4, minimumGpa);
                    statement.executeUpdate();
                }

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                rollback(connection, ex);
                throw ex;
            }
        }
    }

    public void addBatch(String batchName, String programName) throws SQLException {
        String sql = "INSERT INTO batches (batch_name, program_name) VALUES (?, ?)";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, batchName);
            statement.setString(2, programName);
            statement.executeUpdate();
        }
    }

    public void addPeriod(String periodCode) throws SQLException {
        String sql = "INSERT INTO result_periods (period_code, status) VALUES (?, 'IMPORTED')";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, periodCode);
            statement.executeUpdate();
        }
    }

    private void requireBatch(Connection connection, long batchId) throws SQLException {
        String sql = "SELECT 1 FROM batches WHERE batch_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, batchId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("The selected batch does not exist.", "23000");
                }
            }
        }
    }

    private void requireImportedPeriod(Connection connection, String periodCode) throws SQLException {
        String sql = "SELECT status FROM result_periods WHERE period_code = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, periodCode);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !"IMPORTED".equals(result.getString("status"))) {
                    throw new SQLException("The selected result period is unavailable for editing.", "23000");
                }
            }
        }
    }

    private void rollback(Connection connection, Exception cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }
}
