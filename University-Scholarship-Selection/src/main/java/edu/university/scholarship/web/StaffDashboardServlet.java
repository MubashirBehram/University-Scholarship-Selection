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

// Loads the staff dashboard summary counts, rankable periods, and recent selection runs (/staff/dashboard).
@WebServlet("/staff/dashboard")
public class StaffDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try (Connection connection = Db.getConnection()) {
            // Load record counts shown in the dashboard cards.
            request.setAttribute("batchCount", count(connection, "SELECT COUNT(*) FROM batches"));
            request.setAttribute("studentCount", count(connection, "SELECT COUNT(*) FROM students"));
            request.setAttribute("resultCount", count(connection, "SELECT COUNT(*) FROM student_results"));
            request.setAttribute("ruleCount", count(connection, "SELECT COUNT(*) FROM scholarship_rules"));

            // Load IMPORTED result periods so staff can click Rank.
            request.setAttribute("resultPeriods", findImportedPeriods(connection));

            // Load recent selection runs so staff can reopen and confirm them.
            request.setAttribute("selectionRuns", findSelectionRuns(connection));
        } catch (Exception ex) {
            throw new ServletException("Unable to load the staff dashboard. Check the database and schema.", ex);
        }

        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/staff/dashboard.jsp").forward(request, response);
    }

    private long count(Connection connection, String sql) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getLong(1);
        }
    }

    private List<Map<String, String>> findImportedPeriods(Connection connection) throws Exception {
        List<Map<String, String>> periods = new ArrayList<>();
        String sql = "SELECT period_code, status FROM result_periods "
                + "WHERE status = 'IMPORTED' ORDER BY period_code DESC";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Map<String, String> period = new LinkedHashMap<>();
                period.put("code", result.getString("period_code"));
                period.put("status", result.getString("status"));
                periods.add(period);
            }
        }
        return periods;
    }

    private List<Map<String, Object>> findSelectionRuns(Connection connection) throws Exception {
        List<Map<String, Object>> runs = new ArrayList<>();
        String sql = "SELECT r.run_id, r.period_code, r.status, r.created_at, COUNT(c.candidate_id) AS candidate_count "
                + "FROM selection_runs r "
                + "LEFT JOIN candidates c ON c.run_id = r.run_id "
                + "GROUP BY r.run_id, r.period_code, r.status, r.created_at "
                + "ORDER BY r.run_id DESC LIMIT 10";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Map<String, Object> run = new LinkedHashMap<>();
                run.put("run_id", result.getLong("run_id"));
                run.put("period_code", result.getString("period_code"));
                run.put("status", result.getString("status"));
                run.put("created_at", result.getTimestamp("created_at"));
                run.put("candidate_count", result.getInt("candidate_count"));
                runs.add(run);
            }
        }
        return runs;
    }
}
