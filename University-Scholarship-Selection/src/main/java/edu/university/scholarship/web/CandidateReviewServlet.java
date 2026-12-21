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

// Displays the saved ranked candidates for one selection run (/staff/candidates?runId=...).
@WebServlet("/staff/candidates")
public class CandidateReviewServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. Read and check the runId query parameter.
        long runId;
        try {
            runId = Long.parseLong(Web.parameter(request, "runId"));
            if (runId < 1) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "A valid selection run is required.");
            return;
        }

        // 2. Load the run status and its ranked candidates from MariaDB.
        try (Connection connection = Db.getConnection()) {
            String runStatus = findRunStatus(connection, runId);
            if (runStatus == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "The selection run was not found.");
                return;
            }
            request.setAttribute("runId", runId);
            request.setAttribute("runStatus", runStatus);
            request.setAttribute("candidates", findCandidates(connection, runId));
        } catch (Exception ex) {
            throw new ServletException("Unable to load the candidate review. Check the database.", ex);
        }

        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/staff/candidates.jsp").forward(request, response);
    }

    private String findRunStatus(Connection connection, long runId) throws Exception {
        String sql = "SELECT status FROM selection_runs WHERE run_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, runId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getString("status");
                }
                return null;
            }
        }
    }

    private List<Map<String, Object>> findCandidates(Connection connection, long runId) throws Exception {
        List<Map<String, Object>> candidates = new ArrayList<>();
        String sql = "SELECT b.batch_name, c.batch_rank, s.full_name, c.student_id, sr.gpa, "
                + "c.tie_at_cutoff, c.proposed "
                + "FROM candidates c "
                + "JOIN selection_runs r ON r.run_id = c.run_id "
                + "JOIN students s ON s.student_id = c.student_id "
                + "JOIN batches b ON b.batch_id = c.batch_id "
                + "JOIN student_results sr ON sr.student_id = c.student_id AND sr.period_code = r.period_code "
                + "WHERE c.run_id = ? ORDER BY b.batch_name, c.batch_rank";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, runId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Map<String, Object> candidate = new LinkedHashMap<>();
                    candidate.put("batch_name", result.getString("batch_name"));
                    candidate.put("batch_rank", result.getInt("batch_rank"));
                    candidate.put("full_name", result.getString("full_name"));
                    candidate.put("student_id", result.getString("student_id"));
                    candidate.put("gpa", result.getBigDecimal("gpa"));
                    candidate.put("tie_at_cutoff", result.getBoolean("tie_at_cutoff"));
                    candidate.put("proposed", result.getBoolean("proposed"));
                    candidates.add(candidate);
                }
            }
        }
        return candidates;
    }
}
