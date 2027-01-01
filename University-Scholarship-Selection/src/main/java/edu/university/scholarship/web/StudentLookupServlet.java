package edu.university.scholarship.web;

import edu.university.scholarship.config.ScholarshipRecordsDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

// Finds one student by ID and shows their details, results, and scholarship history.
//
// GET /staff/student          shows an empty search box
// GET /staff/student?id=ID    shows that student, or a message if the ID is wrong
@WebServlet("/staff/student")
public class StudentLookupServlet extends HttpServlet {
    private final ScholarshipRecordsDao dao = new ScholarshipRecordsDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String id = Web.parameter(request, "id");
        try {
            if (!id.isEmpty()) {
                String studentId = RecordValidator.studentId(id);
                Map<String, String> student = dao.findStudentDetails(studentId);
                if (student == null) {
                    throw new IllegalArgumentException("No student has the ID " + studentId + ".");
                }
                request.setAttribute("student", student);
                request.setAttribute("results", dao.findResultsOfStudent(studentId));
                request.setAttribute("awards", dao.findAwardsOfStudent(studentId));
            }
        } catch (IllegalArgumentException ex) {
            request.setAttribute("lookupError", ex.getMessage());
        } catch (SQLException ex) {
            throw new ServletException("Unable to load the student. Check the database.", ex);
        }
        request.setAttribute("searchedId", id);
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        request.getRequestDispatcher("/WEB-INF/views/staff/student.jsp").forward(request, response);
    }
}
