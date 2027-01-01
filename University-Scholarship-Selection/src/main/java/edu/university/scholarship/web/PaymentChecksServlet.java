package edu.university.scholarship.web;

import edu.university.scholarship.config.Db;
import edu.university.scholarship.workflow.ScholarshipSelectionFacade;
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
import java.util.concurrent.Executor;

// Displays payment checks for selected scholarship recipients and marks checks as prepared (/staff/checks).
@WebServlet("/staff/checks")
public class PaymentChecksServlet extends HttpServlet {
    private ScholarshipSelectionFacade facade;

    @Override
    public void init() {
        // Emails are sent on the background thread created by RankingExecutorListener.
        facade = new ScholarshipSelectionFacade(
                (Executor) getServletContext().getAttribute(RankingExecutorListener.EMAIL_EXECUTOR_ATTRIBUTE));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try (Connection connection = Db.getConnection()) {
            request.setAttribute("checks", findChecks(connection));
        } catch (Exception ex) {
            throw new ServletException("Unable to load payment checks. Check the database.", ex);
        }
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/staff/checks.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }

        long checkId;
        try {
            checkId = Long.parseLong(Web.parameter(request, "checkId"));
            if (checkId < 1) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            Web.flash(request, "error", "Choose a valid payment check.");
            response.sendRedirect(request.getContextPath() + "/staff/checks");
            return;
        }

        long staffId = Web.staffId(request);
        if (staffId < 1) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        try {
            facade.markCheckPrepared(checkId, staffId);
            Web.flash(request, "success", "Payment check marked as prepared. The collection email is being sent.");
        } catch (IllegalArgumentException ex) {
            Web.flash(request, "error", ex.getMessage());
        } catch (Exception ex) {
            throw new ServletException("Unable to update payment check.", ex);
        }

        response.sendRedirect(request.getContextPath() + "/staff/checks");
    }

    private List<Map<String, Object>> findChecks(Connection connection) throws Exception {
        List<Map<String, Object>> checks = new ArrayList<>();
        String sql = "SELECT pc.check_id, pc.status, pc.prepared_at, "
                + "s.student_id, s.full_name, s.email, b.batch_name, r.period_code, "
                + "aw.status AS award_email_status, cc.status AS collection_email_status "
                + "FROM payment_checks pc "
                + "JOIN candidates c ON c.candidate_id = pc.candidate_id "
                + "JOIN selection_runs r ON r.run_id = c.run_id "
                + "JOIN students s ON s.student_id = c.student_id "
                + "JOIN batches b ON b.batch_id = c.batch_id "
                + "LEFT JOIN email_logs aw ON aw.candidate_id = c.candidate_id AND aw.email_type = 'AWARD' "
                + "LEFT JOIN email_logs cc ON cc.candidate_id = c.candidate_id AND cc.email_type = 'CHECK_COLLECTION' "
                + "ORDER BY pc.check_id DESC";

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("check_id", result.getLong("check_id"));
                row.put("status", result.getString("status"));
                row.put("prepared_at", result.getTimestamp("prepared_at"));
                row.put("student_id", result.getString("student_id"));
                row.put("full_name", result.getString("full_name"));
                row.put("email", result.getString("email"));
                row.put("batch_name", result.getString("batch_name"));
                row.put("period_code", result.getString("period_code"));
                row.put("award_email_status", result.getString("award_email_status"));
                row.put("collection_email_status", result.getString("collection_email_status"));
                checks.add(row);
            }
        }
        return checks;
    }
}
