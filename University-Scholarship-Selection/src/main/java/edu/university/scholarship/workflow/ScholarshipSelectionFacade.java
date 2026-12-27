package edu.university.scholarship.workflow;

import edu.university.scholarship.config.Db;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// Facade pattern: coordinates confirming awards, releasing the result period,
// preparing payment checks, and notifying observers (such as EmailNotificationService).
public final class ScholarshipSelectionFacade {
    private final List<SelectionObserver> observers = new ArrayList<>();

    public ScholarshipSelectionFacade() {
        observers.add(new EmailNotificationService());
    }

    // Confirms staff decisions for a selection run, releases the period, and creates pending checks.
    public void confirmSelectionRun(long runId, long staffId, Set<Long> selectedCandidateIds)
            throws SQLException {
        try (Connection connection = Db.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String periodCode = requirePendingRunPeriod(connection, runId);

                // 1. Save each candidate's final decision (SELECTED or NOT_SELECTED).
                List<Long> candidateIds = findRunCandidateIds(connection, runId);
                String updateDecisionSql = "UPDATE candidates SET decision = ? WHERE candidate_id = ? AND run_id = ?";
                try (PreparedStatement statement = connection.prepareStatement(updateDecisionSql)) {
                    for (Long candidateId : candidateIds) {
                        String decision = selectedCandidateIds.contains(candidateId)
                                ? "SELECTED"
                                : "NOT_SELECTED";
                        statement.setString(1, decision);
                        statement.setLong(2, candidateId);
                        statement.setLong(3, runId);
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }

                // 2. Create a PENDING payment check for every SELECTED candidate.
                String insertCheckSql = "INSERT INTO payment_checks (candidate_id, status) VALUES (?, 'PENDING') "
                        + "ON DUPLICATE KEY UPDATE status = status";
                try (PreparedStatement statement = connection.prepareStatement(insertCheckSql)) {
                    for (Long candidateId : candidateIds) {
                        if (selectedCandidateIds.contains(candidateId)) {
                            statement.setLong(1, candidateId);
                            statement.addBatch();
                        }
                    }
                    statement.executeBatch();
                }

                // 3. Mark the selection run as CONFIRMED.
                String confirmRunSql = "UPDATE selection_runs "
                        + "SET status = 'CONFIRMED', confirmed_by = ?, confirmed_at = CURRENT_TIMESTAMP "
                        + "WHERE run_id = ?";
                try (PreparedStatement statement = connection.prepareStatement(confirmRunSql)) {
                    statement.setLong(1, staffId);
                    statement.setLong(2, runId);
                    statement.executeUpdate();
                }

                // 4. Mark the result period as RELEASED.
                String releasePeriodSql = "UPDATE result_periods "
                        + "SET status = 'RELEASED', released_by = ?, released_at = CURRENT_TIMESTAMP "
                        + "WHERE period_code = ?";
                try (PreparedStatement statement = connection.prepareStatement(releasePeriodSql)) {
                    statement.setLong(1, staffId);
                    statement.setString(2, periodCode);
                    statement.executeUpdate();
                }

                // 5. Notify observers (sends award emails and writes to email_logs).
                for (SelectionObserver observer : observers) {
                    observer.onAwardsConfirmed(connection, runId);
                }

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                rollback(connection, ex);
                throw ex;
            }
        }
    }

    // Marks a payment check as PREPARED and notifies observers to send the collection email.
    public void markCheckPrepared(long checkId, long staffId) throws SQLException {
        try (Connection connection = Db.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long candidateId = findPendingCheckCandidateId(connection, checkId);

                String updateSql = "UPDATE payment_checks "
                        + "SET status = 'PREPARED', prepared_by = ?, prepared_at = CURRENT_TIMESTAMP "
                        + "WHERE check_id = ?";
                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setLong(1, staffId);
                    statement.setLong(2, checkId);
                    statement.executeUpdate();
                }

                for (SelectionObserver observer : observers) {
                    observer.onCheckPrepared(connection, candidateId);
                }

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                rollback(connection, ex);
                throw ex;
            }
        }
    }

    private String requirePendingRunPeriod(Connection connection, long runId) throws SQLException {
        String sql = "SELECT period_code, status FROM selection_runs WHERE run_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, runId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("The selection run was not found.");
                }
                if (!"REVIEW_PENDING".equals(result.getString("status"))) {
                    throw new IllegalArgumentException("This selection run has already been confirmed.");
                }
                return result.getString("period_code");
            }
        }
    }

    private List<Long> findRunCandidateIds(Connection connection, long runId) throws SQLException {
        List<Long> ids = new ArrayList<>();
        String sql = "SELECT candidate_id FROM candidates WHERE run_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, runId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    ids.add(result.getLong("candidate_id"));
                }
            }
        }
        return ids;
    }

    private long findPendingCheckCandidateId(Connection connection, long checkId) throws SQLException {
        String sql = "SELECT candidate_id, status FROM payment_checks WHERE check_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, checkId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("The payment check record was not found.");
                }
                if ("PREPARED".equals(result.getString("status"))) {
                    throw new IllegalArgumentException("This payment check is already marked as prepared.");
                }
                return result.getLong("candidate_id");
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
