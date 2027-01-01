package edu.university.scholarship.web;

import edu.university.scholarship.config.Db;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.Locale;
import java.util.Map;

// Displays and saves messages from the Contact Us page (/contact).
@WebServlet("/contact")
public class ContactServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        showPage(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. Check CSRF token.
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }

        // 2. Read and validate form fields.
        String name = Web.parameter(request, "name");
        String email = Web.parameter(request, "email").toLowerCase(Locale.ROOT);
        String subject = Web.parameter(request, "subject");
        String message = Web.parameter(request, "message");

        if (!Web.validName(name, 2)) {
            showError(request, response, "Name must be 2-120 characters, using letters and single spaces only.");
            return;
        }
        if (!Web.validEmail(email)) {
            showError(request, response, "Enter a valid email address.");
            return;
        }
        if (subject.length() < 3 || subject.length() > 160) {
            showError(request, response, "Subject must be between 3 and 160 characters.");
            return;
        }
        if (message.length() < 10 || message.length() > 3000) {
            showError(request, response, "Message must be between 10 and 3000 characters.");
            return;
        }

        // 3. Save message to contact_messages table.
        String sql = "INSERT INTO contact_messages (sender_name, sender_email, subject, message_body) VALUES (?, ?, ?, ?)";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, subject);
            statement.setString(4, message);
            statement.executeUpdate();

            Web.flash(request, "success", "Your message was sent to the scholarship office.");
            response.sendRedirect(request.getContextPath() + "/contact");
        } catch (Exception ex) {
            throw new ServletException("Unable to save your message. Check the database configuration and try again.", ex);
        }
    }

    // Shows the form again with the error and everything the visitor typed.
    private void showError(HttpServletRequest request, HttpServletResponse response, String message)
            throws ServletException, IOException {
        request.setAttribute("form", Map.of(
                "name", Web.parameter(request, "name"),
                "email", Web.parameter(request, "email"),
                "subject", Web.parameter(request, "subject"),
                "message", Web.parameter(request, "message")));
        Web.flash(request, "error", message);
        showPage(request, response);
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/contact.jsp").forward(request, response);
    }
}
