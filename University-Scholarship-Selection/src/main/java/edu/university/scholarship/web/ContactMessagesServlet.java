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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Displays Contact Us submissions for signed-in staff (/staff/messages).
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

    private List<Map<String, Object>> findMessages(Connection connection) throws Exception {
        List<Map<String, Object>> messages = new ArrayList<>();
        String sql = "SELECT sender_name, sender_email, subject, message_body, created_at "
                + "FROM contact_messages ORDER BY message_id DESC LIMIT 50";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("sender_name", result.getString("sender_name"));
                row.put("sender_email", result.getString("sender_email"));
                row.put("subject", result.getString("subject"));
                row.put("message_body", result.getString("message_body"));
                row.put("created_at", result.getTimestamp("created_at"));
                messages.add(row);
            }
        }
        return messages;
    }
}
