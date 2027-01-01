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

// Lets signed-in staff view, update, and delete their own account (/staff/account).
@WebServlet("/staff/account")
public class StaffAccountServlet extends HttpServlet {
    private final StaffUserDao staffUsers = new StaffUserDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            StaffUser user = staffUsers.findById(Web.staffId(request));
            if (user == null) {
                // The account was deleted in another browser.
                request.getSession().invalidate();
                response.sendRedirect(request.getContextPath() + "/login");
                return;
            }
            request.setAttribute("fullNameValue", user.fullName());
            request.setAttribute("usernameValue", user.username());
            request.setAttribute("emailValue", user.email());
        } catch (SQLException ex) {
            throw new ServletException("Unable to load the staff account. Check the database.", ex);
        }
        showPage(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }
        String message;
        try {
            StaffUser user = staffUsers.findById(Web.staffId(request));
            if (user == null) {
                throw new IllegalArgumentException("That account no longer exists.");
            }
            // Every change needs the current password, in case the computer was left signed in.
            String currentPassword = request.getParameter("currentPassword");
            if (currentPassword == null || !staffUsers.passwordMatches(user, currentPassword)) {
                throw new IllegalArgumentException("The current password is not correct. Nothing was changed.");
            }

            switch (Web.parameter(request, "action")) {
                case "profile" -> {
                    updateProfile(request, user.id());
                    message = "Your account details were updated.";
                }
                case "password" -> {
                    updatePassword(request, user.id());
                    message = "Your password was changed.";
                }
                case "delete" -> {
                    staffUsers.delete(user.id());
                    request.getSession().invalidate();
                    Web.flash(request, "success", "Your staff account was deleted.");
                    response.sendRedirect(request.getContextPath() + "/login");
                    return;
                }
                default -> throw new IllegalArgumentException("Choose a valid account action.");
            }
            Web.flash(request, "success", message);
        } catch (IllegalArgumentException ex) {
            Web.flash(request, "error", ex.getMessage());
        } catch (SQLException ex) {
            if (ex.getErrorCode() == Web.DUPLICATE_VALUE) {
                Web.flash(request, "error", "Another account already uses that username or email address.");
            } else if (ex.getErrorCode() == Web.RECORD_IN_USE) {
                Web.flash(request, "error",
                        "This account created selection runs or released awards, so it must be kept.");
            } else {
                throw new ServletException("Unable to update the staff account. Check the database.", ex);
            }
        }
        response.sendRedirect(request.getContextPath() + "/staff/account");
    }

    private void updateProfile(HttpServletRequest request, long staffId) throws SQLException {
        String name = Web.parameter(request, "fullName");
        String username = Web.parameter(request, "username").toLowerCase(Locale.ROOT);
        String email = Web.parameter(request, "email").toLowerCase(Locale.ROOT);
        if (!Web.validFullName(name)) {
            throw new IllegalArgumentException(Web.FULL_NAME_RULE);
        }
        if (!Web.validUsername(username)) {
            throw new IllegalArgumentException(Web.USERNAME_RULE);
        }
        if (!Web.validStaffEmail(email)) {
            throw new IllegalArgumentException(Web.STAFF_EMAIL_RULE);
        }
        staffUsers.updateProfile(staffId, name, username, email);
        request.getSession().setAttribute("staffName", name);
    }

    private void updatePassword(HttpServletRequest request, long staffId) throws SQLException {
        String password = request.getParameter("newPassword");
        if (!Web.validPassword(password)) {
            throw new IllegalArgumentException(Web.PASSWORD_RULE);
        }
        if (!password.equals(request.getParameter("confirmPassword"))) {
            throw new IllegalArgumentException("The new password and its confirmation do not match.");
        }
        staffUsers.updatePassword(staffId, password);
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/staff/account.jsp").forward(request, response);
    }
}
