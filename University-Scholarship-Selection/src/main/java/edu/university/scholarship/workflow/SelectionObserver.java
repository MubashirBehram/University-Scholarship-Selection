package edu.university.scholarship.workflow;

import java.sql.Connection;

// Observer pattern: notified when staff confirm scholarship awards or prepare a payment check.
public interface SelectionObserver {
    void onAwardsConfirmed(Connection connection, long runId);

    void onCheckPrepared(Connection connection, long candidateId);
}
