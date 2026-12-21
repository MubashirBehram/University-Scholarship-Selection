package edu.university.scholarship.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/chatbot")
public class ChatbotServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Needed for both the FAQ form and the Sign out button in the top navigation bar.
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        request.getRequestDispatcher("/WEB-INF/views/Chatbot.jsp").forward(request, response);
    }
}
