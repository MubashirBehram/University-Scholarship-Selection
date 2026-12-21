package edu.university.scholarship.web;

import edu.university.scholarship.config.Db;
import edu.university.scholarship.security.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Arrays;
import java.util.Locale;

// Handles staff sign-in (/login) and sign-out (/logout).
@WebServlet(urlPatterns = {"/login", "/logout"})
public class AuthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/logout".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. Check CSRF token.
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }

        // 2. Handle sign-out request.
        if ("/logout".equals(request.getServletPath())) {
            if (request.getSession(false) != null) {
                request.getSession(false).invalidate();
            }
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        // 3. Validate email and password fields (errors are shown under each field in login.jsp).
        String email = Web.parameter(request, "email").toLowerCase(Locale.ROOT);
        String password = request.getParameter("password");

        boolean hasError = false;
        if (!Web.validEmail(email)) {
            request.setAttribute("emailError", "Enter a valid email address.");
            hasError = true;
        }
        if (password == null || password.isBlank()) {
            request.setAttribute("passwordError", "Enter your password.");
            hasError = true;
        } else if (password.length() > Web.MAX_PASSWORD_LENGTH) {
            request.setAttribute("passwordError", "Password must be 128 characters or fewer.");
            hasError = true;
        }

        if (hasError) {
            showLoginPage(request, response, email);
            return;
        }

        // 4. Look up the staff account and verify the hashed password.
        String sql = "SELECT staff_id, full_name, password_hash FROM staff_users WHERE email = ?";
        char[] passwordChars = password.toCharArray();
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !PasswordUtil.verify(passwordChars, result.getString("password_hash"))) {
                    request.setAttribute("loginError", "The email or password was not recognized.");
                    showLoginPage(request, response, email);
                    return;
                }

                // 5. Login succeeded: start a fresh session ID and save staff info.
                request.changeSessionId();
                request.getSession().setAttribute("staffId", result.getLong("staff_id"));
                request.getSession().setAttribute("staffName", result.getString("full_name"));
                request.getSession().removeAttribute("csrfToken");
            }

            response.sendRedirect(request.getContextPath() + "/staff/dashboard");
        } catch (Exception ex) {
            throw new ServletException("Unable to sign in. Check the database configuration and try again.", ex);
        } finally {
            Arrays.fill(passwordChars, '\0');
        }
    }

    private void showLoginPage(HttpServletRequest request, HttpServletResponse response, String email)
            throws ServletException, IOException {
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        request.setAttribute("emailValue", email);
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }
}
