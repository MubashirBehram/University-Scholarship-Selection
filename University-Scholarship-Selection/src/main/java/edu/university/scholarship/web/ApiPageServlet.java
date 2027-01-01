package edu.university.scholarship.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Shows the page where staff can read about the REST API and send test requests (/staff/api).
@WebServlet("/staff/api")
public class ApiPageServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        request.getRequestDispatcher("/WEB-INF/views/staff/api.jsp").forward(request, response);
    }
}
