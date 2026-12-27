package edu.university.scholarship.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

// Shared helper methods used by the servlets for forms, validation, sessions, and CSRF protection.
public final class Web {
    // Username/full-name, email, and password rules (easy to change here if your instructor asks)
    public static final int MIN_FULL_NAME_LENGTH = 12;
    public static final int MIN_STAFF_EMAIL_LENGTH = 12;
    public static final int MIN_PASSWORD_LENGTH = 12;
    public static final int MAX_PASSWORD_LENGTH = 128;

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
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        String expected = (String) session.getAttribute("csrfToken");
        String actual = request.getParameter("_csrf");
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

    public static boolean validFullName(String name) {
        return name != null
                && name.length() >= MIN_FULL_NAME_LENGTH
                && name.length() <= 120
                && name.matches("[\\p{L}][\\p{L} .'-]{11,119}");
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

    public static String context(HttpServletRequest request) {
        return request.getContextPath();
    }
}
