package edu.university.scholarship.config;

// One row of the staff_users table. Accounts made before usernames were added have a null username.
public record StaffUser(long id, String fullName, String username, String email, String passwordHash) {
}
