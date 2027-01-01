package edu.university.scholarship.workflow;

import edu.university.scholarship.config.Db;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

// Facade pattern: coordinates confirming awards, releasing the result period,
// preparing payment checks, and notifying observers (such as EmailNotificationService).
public final class ScholarshipSelectionFacade {
    private static final Logger LOGGER = Logger.getLogger(ScholarshipSelectionFacade.class.getName());

    private final List<SelectionObserver> observers;
    private final Executor background;
    private final int waitSeconds;

    // "background" runs the notifications on another thread, so staff do not wait for the mail server.
    public ScholarshipSelectionFacade(Executor background) {
        this(background, List.of(new EmailNotificationService()), readWaitSeconds());
    }

    // Lets unit tests supply their own observers and waiting time.
    ScholarshipSelectionFacade(Executor background, List<SelectionObserver> observers, int waitSeconds) {
        this.background = background;
        this.observers = observers;
        this.waitSeconds = waitSeconds;
    }

    // Confirms staff decisions for a selection run, releases the period, and creates pending checks.
    public void confirmSelectionRun(long runId, long staffId, Set<Long> selectedCandidateIds)
            throws SQLException {
        try (Connection connection = Db.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String periodCode = requireConfirmableRun(connection, runId);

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

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                rollback(connection, ex);
                throw ex;
            }
        }

        // 5. After the commit, notify observers (sends award emails and writes to email_logs).
        notifyObservers(observer -> observer.onAwardsConfirmed(runId));
    }

    // Marks a payment check as PREPARED and notifies observers to send the collection email.
    public void markCheckPrepared(long checkId, long staffId) throws SQLException {
        long candidateId;
        try (Connection connection = Db.getConnection()) {
            connection.setAutoCommit(false);
            try {
                candidateId = findPendingCheckCandidateId(connection, checkId);

                String updateSql = "UPDATE payment_checks "
                        + "SET status = 'PREPARED', prepared_by = ?, prepared_at = CURRENT_TIMESTAMP "
                        + "WHERE check_id = ?";
                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setLong(1, staffId);
                    statement.setLong(2, checkId);
                    statement.executeUpdate();
                }

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                rollback(connection, ex);
                throw ex;
            }
        }
        notifyObservers(observer -> observer.onCheckPrepared(candidateId));
    }

    // Queues one background task per observer. The award is already saved, so a failed notification is
    // logged and never undoes it.
    void notifyObservers(Consumer<SelectionObserver> notification) {
        CountDownLatch unfinished = new CountDownLatch(observers.size());
        for (SelectionObserver observer : observers) {
            try {
                background.execute(() -> {
                    try {
                        notification.accept(observer);
                    } catch (RuntimeException ex) {
                        LOGGER.log(Level.WARNING, "A notification failed.", ex);
                    } finally {
                        unfinished.countDown();
                    }
                });
            } catch (RejectedExecutionException ex) {
                unfinished.countDown();
                LOGGER.log(Level.WARNING, "A notification was skipped because the server is stopping.", ex);
            }
        }
        try {
            // With 0 seconds this returns at once. Tasks that are still running carry on.
            unfinished.await(waitSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    // The online host can pause the app between requests, which would stall the email thread.
    // start-tomcat-container.sh sets EMAIL_WAIT_SECONDS there, so the request waits for the emails.
    private static int readWaitSeconds() {
        String value = System.getenv("EMAIL_WAIT_SECONDS");
        return value != null && value.matches("\\d{1,2}") ? Integer.parseInt(value) : 0;
    }

    // Deletes a ranked list that has not been confirmed, so records can be corrected and ranked again.
    public void discardRun(long runId) throws SQLException {
        try (Connection connection = Db.getConnection()) {
            connection.setAutoCommit(false);
            try {
                requireRunStatus(findRunForUpdate(connection, runId)[1]);
                for (String table : List.of("selection_exceptions", "candidates", "selection_runs")) {
                    String sql = "DELETE FROM " + table + " WHERE run_id = ?";
                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        statement.setLong(1, runId);
                        statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                rollback(connection, ex);
                throw ex;
            }
        }
    }

    // Checks that a run can be confirmed and returns its period code.
    // FOR UPDATE locks the run and its period until commit, so if two staff members confirm at the
    // same moment, the second one waits and then sees that the period is already released.
    private String requireConfirmableRun(Connection connection, long runId) throws SQLException {
        String[] run = findRunForUpdate(connection, runId);
        String periodCode = run[0];
        String sql = "SELECT status FROM result_periods WHERE period_code = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, periodCode);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                requireConfirmable(run[1], result.getString("status"), periodCode);
            }
        }
        return periodCode;
    }

    // Awards can be confirmed once per result period, even if the period was ranked several times.
    static void requireConfirmable(String runStatus, String periodStatus, String periodCode) {
        requireRunStatus(runStatus);
        if (!"IMPORTED".equals(periodStatus)) {
            throw new IllegalArgumentException("Awards for " + periodCode
                    + " were already confirmed in another run. Discard this run.");
        }
    }

    private static void requireRunStatus(String runStatus) {
        if (!"REVIEW_PENDING".equals(runStatus)) {
            throw new IllegalArgumentException("This selection run has already been confirmed.");
        }
    }

    // Returns the period code and status of a run, and locks the run until the transaction ends.
    private String[] findRunForUpdate(Connection connection, long runId) throws SQLException {
        String sql = "SELECT period_code, status FROM selection_runs WHERE run_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, runId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("The selection run was not found.");
                }
                return new String[] {result.getString("period_code"), result.getString("status")};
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

    // FOR UPDATE makes a second staff member wait, so the same check cannot send two emails.
    private long findPendingCheckCandidateId(Connection connection, long checkId) throws SQLException {
        String sql = "SELECT candidate_id, status FROM payment_checks WHERE check_id = ? FOR UPDATE";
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
