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
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Displays, resolves, and deletes Contact Us submissions for signed-in staff (/staff/messages).
@WebServlet("/staff/messages")
public class ContactMessagesServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try (Connection connection = Db.getConnection()) {
            request.setAttribute("messages", findMessages(connection));
        } catch (Exception ex) {
            throw new ServletException("Unable to load contact messages. Check the database.", ex);
        }
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/staff/messages.jsp").forward(request, response);
    }

    // Marks one message as resolved, reopens it, or deletes it.
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }
        try {
            long messageId = RecordValidator.id(Web.parameter(request, "messageId"), "message");
            String message = switch (Web.parameter(request, "action")) {
                case "resolve" -> {
                    update("UPDATE contact_messages SET resolved = TRUE WHERE message_id = ?", messageId);
                    yield "The message was marked as resolved.";
                }
                case "reopen" -> {
                    update("UPDATE contact_messages SET resolved = FALSE WHERE message_id = ?", messageId);
                    yield "The message was reopened.";
                }
                case "delete" -> {
                    update("DELETE FROM contact_messages WHERE message_id = ?", messageId);
                    yield "The message was deleted.";
                }
                default -> throw new IllegalArgumentException("Choose a valid message action.");
            };
            Web.flash(request, "success", message);
        } catch (IllegalArgumentException ex) {
            Web.flash(request, "error", ex.getMessage());
        } catch (SQLException ex) {
            throw new ServletException("Unable to update the message. Check the database.", ex);
        }
        response.sendRedirect(request.getContextPath() + "/staff/messages");
    }

    private void update(String sql, long messageId) throws SQLException {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, messageId);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("That message no longer exists.");
            }
        }
    }

    private List<Map<String, Object>> findMessages(Connection connection) throws Exception {
        List<Map<String, Object>> messages = new ArrayList<>();
        String sql = "SELECT message_id, sender_name, sender_email, subject, message_body, resolved, created_at "
                + "FROM contact_messages ORDER BY resolved, message_id DESC LIMIT 50";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("message_id", result.getLong("message_id"));
                row.put("sender_name", result.getString("sender_name"));
                row.put("sender_email", result.getString("sender_email"));
                row.put("subject", result.getString("subject"));
                row.put("message_body", result.getString("message_body"));
                row.put("resolved", result.getBoolean("resolved"));
                row.put("created_at", result.getTimestamp("created_at"));
                messages.add(row);
            }
        }
        return messages;
    }
}
