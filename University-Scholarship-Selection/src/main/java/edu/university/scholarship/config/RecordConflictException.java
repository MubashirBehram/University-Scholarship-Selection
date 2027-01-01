package edu.university.scholarship.config;

// Thrown when the values are valid but a database rule blocks the change,
// for example deleting a student who already has released results.
// The REST API answers these with 409 Conflict and plain validation errors with 400 Bad Request.
public final class RecordConflictException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public RecordConflictException(String message) {
        super(message);
    }
}
