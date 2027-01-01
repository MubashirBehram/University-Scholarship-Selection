package edu.university.scholarship.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.regex.Pattern;

// Shared helper methods used by the servlets for forms, validation, sessions, and CSRF protection.
public final class Web {
    // Username/full-name, email, and password rules (easy to change here if your instructor asks)
    public static final int MIN_FULL_NAME_LENGTH = 12;
    public static final int MIN_STAFF_EMAIL_LENGTH = 12;
    public static final int MIN_PASSWORD_LENGTH = 12;
    public static final int MAX_PASSWORD_LENGTH = 128;

    // Messages shown when a rule is broken.
    public static final String FULL_NAME_RULE =
            "Full name must be 12-120 characters, using letters and single spaces only.";
    public static final String USERNAME_RULE =
            "Username must be 4-30 characters, using both letters and numbers and nothing else.";
    public static final String STAFF_EMAIL_RULE =
            "Work email must be at least 12 characters and a valid email address.";
    public static final String PASSWORD_RULE =
            "Password must be 12-128 characters with uppercase and lowercase letters, a number, and a symbol.";

    // MariaDB and MySQL error numbers for the two conflicts that staff can cause.
    public static final int DUPLICATE_VALUE = 1062;
    public static final int RECORD_IN_USE = 1451;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private Web() {
    }

    // Returns the session's CSRF token, creating one if it does not exist yet.
    public static String csrfToken(HttpSession session) {
        String token = (String) session.getAttribute("csrfToken");
        if (token == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute("csrfToken", token);
        }
        return token;
    }

    // Checks that the hidden _csrf form value matches the session's token.
    public static boolean validCsrf(HttpServletRequest request) {
        return csrfMatches(request, request.getParameter("_csrf"));
    }

    public static boolean csrfMatches(HttpServletRequest request, String actual) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        String expected = (String) session.getAttribute("csrfToken");
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    // Reads a form parameter and trims spaces (returns empty string if missing).
    public static String parameter(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null) {
            return "";
        }
        return value.trim();
    }

    public static boolean validEmail(String email) {
        return email != null && email.length() <= 254 && EMAIL_PATTERN.matcher(email).matches();
    }

    // Staff login/sign-up email must be at least 12 characters and a valid email address.
    public static boolean validStaffEmail(String email) {
        return validEmail(email) && email.length() >= MIN_STAFF_EMAIL_LENGTH;
    }

    // Names may contain letters only, with single spaces between words.
    public static boolean validName(String name, int minimumLength) {
        return name != null
                && name.length() >= minimumLength
                && name.length() <= 120
                && name.matches("\\p{L}+( \\p{L}+)*");
    }

    public static boolean validFullName(String name) {
        return validName(name, MIN_FULL_NAME_LENGTH);
    }

    // A username needs at least one letter and at least one number, and no other characters.
    public static boolean validUsername(String username) {
        return username != null && username.matches("(?=.*[A-Za-z])(?=.*[0-9])[A-Za-z0-9]{4,30}");
    }

    // Checks password length and required character types: uppercase, lowercase, digit, and symbol.
    public static boolean validPassword(String password) {
        if (password == null) {
            return false;
        }
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            return false;
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSymbol = false;

        for (char ch : password.toCharArray()) {
            if (Character.isUpperCase(ch)) {
                hasUpper = true;
            } else if (Character.isLowerCase(ch)) {
                hasLower = true;
            } else if (Character.isDigit(ch)) {
                hasDigit = true;
            } else {
                hasSymbol = true;
            }
        }

        return hasUpper && hasLower && hasDigit && hasSymbol;
    }

    // Returns the signed-in staff member's ID, or -1 if nobody is logged in.
    public static long staffId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return -1L;
        }
        Object value = session.getAttribute("staffId");
        if (value instanceof Long) {
            return (Long) value;
        }
        return -1L;
    }

    // Stores a one-time message (success, error, info, warning) to show after a redirect.
    public static void flash(HttpServletRequest request, String type, String message) {
        HttpSession session = request.getSession();
        session.setAttribute("flashType", type);
        session.setAttribute("flashMessage", message);
    }

    // Moves a saved one-time message from the session onto the request, then clears it.
    public static void consumeFlash(HttpServletRequest request) {
        HttpSession session = request.getSession();
        request.setAttribute("flashType", session.getAttribute("flashType"));
        request.setAttribute("flashMessage", session.getAttribute("flashMessage"));
        session.removeAttribute("flashType");
        session.removeAttribute("flashMessage");
    }

    // Explains a database conflict in plain words, or returns null if the error is something else.
    public static String conflictMessage(SQLException ex) {
        return switch (ex.getErrorCode()) {
            case DUPLICATE_VALUE -> "That record already exists. Edit the existing record instead.";
            case RECORD_IN_USE -> "Other records still use this one, so it cannot be changed or deleted.";
            default -> null;
        };
    }
}
