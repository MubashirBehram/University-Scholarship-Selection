package edu.university.scholarship.config;

import edu.university.scholarship.security.PasswordUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;

// DAO pattern: create, read, update, and delete for staff accounts.
public final class StaffUserDao {
    private static final String COLUMNS = "SELECT staff_id, full_name, username, email, password_hash FROM staff_users ";

    // Returns the account if the password is right, or null. "login" is a username or an email address.
    public StaffUser authenticate(String login, String password) throws SQLException {
        StaffUser user = find(COLUMNS + "WHERE email = ? OR username = ?", login, login);
        return user != null && passwordMatches(user, password) ? user : null;
    }

    public StaffUser findById(long staffId) throws SQLException {
        return find(COLUMNS + "WHERE staff_id = ?", staffId);
    }

    public void create(String fullName, String username, String email, String password) throws SQLException {
        update("INSERT INTO staff_users (full_name, username, email, password_hash) VALUES (?, ?, ?, ?)",
                fullName, username, email, hash(password));
    }

    public void updateProfile(long staffId, String fullName, String username, String email) throws SQLException {
        update("UPDATE staff_users SET full_name = ?, username = ?, email = ? WHERE staff_id = ?",
                fullName, username, email, staffId);
    }

    public void updatePassword(long staffId, String password) throws SQLException {
        update("UPDATE staff_users SET password_hash = ? WHERE staff_id = ?", hash(password), staffId);
    }

    public void delete(long staffId) throws SQLException {
        update("DELETE FROM staff_users WHERE staff_id = ?", staffId);
    }

    public boolean passwordMatches(StaffUser user, String password) {
        char[] chars = password.toCharArray();
        try {
            return PasswordUtil.verify(chars, user.passwordHash());
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    private String hash(String password) {
        char[] chars = password.toCharArray();
        try {
            return PasswordUtil.hash(chars);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    private StaffUser find(String sql, Object... values) throws SQLException {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return null;
                }
                return new StaffUser(row.getLong("staff_id"), row.getString("full_name"),
                        row.getString("username"), row.getString("email"), row.getString("password_hash"));
            }
        }
    }

    private void update(String sql, Object... values) throws SQLException {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            statement.executeUpdate();
        }
    }

    private void bind(PreparedStatement statement, Object... values) throws SQLException {
        for (int i = 0; i < values.length; i++) {
            statement.setObject(i + 1, values[i]);
        }
    }
}
