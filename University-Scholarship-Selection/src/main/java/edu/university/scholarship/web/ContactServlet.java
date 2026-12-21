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

// Displays and saves messages from the Contact Us page (/contact).
@WebServlet("/contact")
public class ContactServlet extends HttpServlet {
    private static final String NAME_PATTERN = "[\\p{L}][\\p{L} .'-]{1,119}";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/contact.jsp").forward(request, response);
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

        if (name.length() < 2 || name.length() > 120 || !name.matches(NAME_PATTERN)) {
            redirectWithMessage(request, response, "error", "Enter a valid name between 2 and 120 characters.");
            return;
        }
        if (!Web.validEmail(email)) {
            redirectWithMessage(request, response, "error", "Enter a valid email address.");
            return;
        }
        if (subject.length() < 3 || subject.length() > 160) {
            redirectWithMessage(request, response, "error", "Subject must be between 3 and 160 characters.");
            return;
        }
        if (message.length() < 10 || message.length() > 3000) {
            redirectWithMessage(request, response, "error", "Message must be between 10 and 3000 characters.");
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

            redirectWithMessage(request, response, "success", "Your message was sent to the scholarship office.");
        } catch (Exception ex) {
            throw new ServletException("Unable to save your message. Check the database configuration and try again.", ex);
        }
    }

    private void redirectWithMessage(HttpServletRequest request, HttpServletResponse response,
            String type, String message) throws IOException {
        Web.flash(request, type, message);
        response.sendRedirect(request.getContextPath() + "/contact");
    }
}
