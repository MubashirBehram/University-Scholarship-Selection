package edu.university.scholarship.web;

import edu.university.scholarship.config.StaffUser;
import edu.university.scholarship.config.StaffUserDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;

// Handles staff sign-in (/login) and sign-out (/logout).
@WebServlet(urlPatterns = {"/login", "/logout"})
public class AuthServlet extends HttpServlet {
    private final StaffUserDao staffUsers = new StaffUserDao();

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

        // 3. Validate fields in order: username or email first, then password.
        String login = Web.parameter(request, "login").toLowerCase(Locale.ROOT);
        String password = request.getParameter("password");

        if (!Web.validUsername(login) && !Web.validStaffEmail(login)) {
            request.setAttribute("loginNameError", "Enter your username (letters and numbers) or your full work email.");
            showLoginPage(request, response, login);
            return;
        }
        if (!Web.validPassword(password)) {
            request.setAttribute("passwordError", Web.PASSWORD_RULE);
            showLoginPage(request, response, login);
            return;
        }

        // 4. Look up the staff account and verify the hashed password.
        try {
            StaffUser user = staffUsers.authenticate(login, password);
            if (user == null) {
                request.setAttribute("loginError", "The username, email, or password was not recognized.");
                showLoginPage(request, response, login);
                return;
            }

            // 5. Login succeeded: start a fresh session ID and save staff info.
            request.changeSessionId();
            request.getSession().setAttribute("staffId", user.id());
            request.getSession().setAttribute("staffName", user.fullName());
            request.getSession().removeAttribute("csrfToken");
            response.sendRedirect(request.getContextPath() + "/staff/dashboard");
        } catch (SQLException ex) {
            throw new ServletException("Unable to sign in. Check the database configuration and try again.", ex);
        }
    }

    private void showLoginPage(HttpServletRequest request, HttpServletResponse response, String login)
            throws ServletException, IOException {
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        request.setAttribute("loginValue", login);
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }
}
