package edu.university.scholarship.web;

import edu.university.scholarship.config.Db;
import edu.university.scholarship.security.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Locale;

// Handles new staff account registration (/register) using an invitation code.
@WebServlet("/register")
public class StaffRegistrationServlet extends HttpServlet {
    // Demo fallback if STAFF_INVITE_CODE is not set as an environment variable.
    private static final String DEMO_INVITE_CODE = "qwerty123";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. Check CSRF token.
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }

        // 2. Read form fields.
        String name = Web.parameter(request, "fullName");
        String email = Web.parameter(request, "email").toLowerCase(Locale.ROOT);
        String password = request.getParameter("password");
        String confirmation = request.getParameter("confirmPassword");
        String invite = request.getParameter("inviteCode");

        // 3. Validate fields strictly in top-to-bottom order and show the error below the first invalid field.
        if (!Web.validFullName(name)) {
            request.setAttribute("fullNameError",
                    "Full name must be at least 12 characters (letters, spaces, hyphens, apostrophes, or periods).");
            showRegisterPage(request, response, name, email);
            return;
        }
        if (!Web.validStaffEmail(email)) {
            request.setAttribute("emailError",
                    "Work email must be at least 12 characters and a valid email address.");
            showRegisterPage(request, response, name, email);
            return;
        }
        if (!Web.validPassword(password)) {
            request.setAttribute("passwordError",
                    "Password must be 12-128 characters with uppercase and lowercase letters, a number, and a symbol.");
            showRegisterPage(request, response, name, email);
            return;
        }
        if (confirmation == null || !password.equals(confirmation)) {
            request.setAttribute("confirmPasswordError", "Password and confirmation password do not match.");
            showRegisterPage(request, response, name, email);
            return;
        }

        String expectedInvite = getExpectedInviteCode();
        if (invite == null || !MessageDigest.isEqual(
                expectedInvite.getBytes(StandardCharsets.UTF_8),
                invite.getBytes(StandardCharsets.UTF_8))) {
            request.setAttribute("inviteCodeError", "The staff invitation code is invalid.");
            showRegisterPage(request, response, name, email);
            return;
        }

        // 4. Hash the password and insert the new staff user into the database.
        String sql = "INSERT INTO staff_users (full_name, email, password_hash) VALUES (?, ?, ?)";
        char[] passwordChars = password.toCharArray();
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, PasswordUtil.hash(passwordChars));
            statement.executeUpdate();

            Web.flash(request, "success", "Staff account created. You can now sign in.");
            response.sendRedirect(request.getContextPath() + "/login");
        } catch (SQLException ex) {
            if ("23000".equals(ex.getSQLState())) {
                request.setAttribute("emailError", "An account already exists for that email address.");
                showRegisterPage(request, response, name, email);
                return;
            }
            throw new ServletException("Unable to create the staff account. Check the database configuration.", ex);
        } finally {
            Arrays.fill(passwordChars, '\0');
        }
    }

    private String getExpectedInviteCode() {
        String code = System.getenv("STAFF_INVITE_CODE");
        if (code == null || code.isBlank()) {
            code = System.getProperty("STAFF_INVITE_CODE");
        }
        if (code == null || code.isBlank()) {
            return DEMO_INVITE_CODE;
        }
        return code;
    }

    private void showRegisterPage(HttpServletRequest request, HttpServletResponse response,
            String name, String email) throws ServletException, IOException {
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        request.setAttribute("fullNameValue", name);
        request.setAttribute("emailValue", email);
        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }
}
