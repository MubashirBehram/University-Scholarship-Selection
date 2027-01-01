package edu.university.scholarship.workflow;

// Observer pattern: notified after staff confirm scholarship awards or prepare a payment check.
// The change is already saved at this point, and the methods run on a background thread.
public interface SelectionObserver {
    void onAwardsConfirmed(long runId);

    void onCheckPrepared(long candidateId);
}
