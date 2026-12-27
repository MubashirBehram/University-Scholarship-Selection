package edu.university.scholarship.web;

import edu.university.scholarship.config.ScholarshipRecordsDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Locale;

// Handles the Manage Records page (/staff/records) using ScholarshipRecordsDao.
@WebServlet("/staff/records")
public class ScholarshipRecordsServlet extends HttpServlet {
    // Easy-to-edit limits for student results and scholarship rules.
    private static final int MIN_SLOTS = 1;
    private static final int MAX_SLOTS = 100;
    private static final BigDecimal MAX_GPA = new BigDecimal("4.00");

    private final ScholarshipRecordsDao recordsDao = new ScholarshipRecordsDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("batches", recordsDao.findBatches());
            request.setAttribute("periods", recordsDao.findPeriods());
        } catch (SQLException ex) {
            throw new ServletException("Unable to load batches and result periods. Check the database.", ex);
        }
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/staff/records.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. Check CSRF token.
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }

        // 2. Run whichever form was submitted on records.jsp.
        String action = Web.parameter(request, "action");
        try {
            if ("add-student-result".equals(action)) {
                addStudentResult(request);
            } else if ("save-rule".equals(action)) {
                saveRule(request);
            } else if ("add-batch".equals(action)) {
                addBatch(request);
            } else if ("add-period".equals(action)) {
                addPeriod(request);
            } else {
                throw new IllegalArgumentException("Choose a valid records action.");
            }
            Web.flash(request, "success", "The scholarship record was saved.");
        } catch (IllegalArgumentException ex) {
            Web.flash(request, "error", ex.getMessage());
        } catch (SQLException ex) {
            if ("23000".equals(ex.getSQLState())) {
                Web.flash(request, "error",
                        "The record conflicts with an existing student, batch, or result period.");
            } else {
                throw new ServletException("Unable to save the scholarship record. Check the database.", ex);
            }
        }

        response.sendRedirect(request.getContextPath() + "/staff/records");
    }

    private void addStudentResult(HttpServletRequest request) throws SQLException {
        String studentId = Web.parameter(request, "studentId");
        String fullName = Web.parameter(request, "fullName");
        String email = Web.parameter(request, "email").toLowerCase(Locale.ROOT);

        if (!studentId.matches("[A-Za-z0-9-]{2,32}")) {
            throw new IllegalArgumentException("Student ID must be 2-32 letters, numbers, or hyphens.");
        }
        if (fullName.length() < 2 || fullName.length() > 120
                || !fullName.matches("[\\p{L}][\\p{L} .'-]{1,119}")) {
            throw new IllegalArgumentException("Enter a valid student name between 2 and 120 characters.");
        }
        if (!Web.validEmail(email)) {
            throw new IllegalArgumentException("Enter a valid student email address.");
        }

        long batchId = parsePositiveLong(Web.parameter(request, "batchId"), "batch");
        String periodCode = parsePeriodCode(request);
        BigDecimal gpa = parseGpa(Web.parameter(request, "gpa"), "GPA");

        recordsDao.addStudentResult(studentId, batchId, fullName, email, periodCode, gpa);
    }

    private void saveRule(HttpServletRequest request) throws SQLException {
        int slots;
        try {
            slots = Integer.parseInt(Web.parameter(request, "slots"));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Scholarship slots must be a whole number from " + MIN_SLOTS + " to " + MAX_SLOTS + ".");
        }
        if (slots < MIN_SLOTS || slots > MAX_SLOTS) {
            throw new IllegalArgumentException(
                    "Scholarship slots must be a whole number from " + MIN_SLOTS + " to " + MAX_SLOTS + ".");
        }

        long batchId = parsePositiveLong(Web.parameter(request, "batchId"), "batch");
        String periodCode = parsePeriodCode(request);
        BigDecimal minimumGpa = parseGpa(Web.parameter(request, "minimumGpa"), "Minimum GPA");

        recordsDao.saveScholarshipRule(batchId, periodCode, slots, minimumGpa);
    }

    private void addBatch(HttpServletRequest request) throws SQLException {
        String batchName = Web.parameter(request, "batchName");
        String programName = Web.parameter(request, "programName");
        if (!batchName.matches("[A-Za-z0-9][A-Za-z0-9._-]{1,79}")) {
            throw new IllegalArgumentException("Batch name must be 2-80 letters, numbers, or hyphens.");
        }
        if (programName.length() < 2 || programName.length() > 120) {
            throw new IllegalArgumentException("Program name must be 2-120 characters.");
        }
        recordsDao.addBatch(batchName, programName);
    }

    private void addPeriod(HttpServletRequest request) throws SQLException {
        String periodCode = parsePeriodCode(request);
        recordsDao.addPeriod(periodCode);
    }

    private long parsePositiveLong(String value, String fieldName) {
        try {
            long number = Long.parseLong(value);
            if (number > 0) {
                return number;
            }
        } catch (NumberFormatException ex) {
            // Fall through to the error message below.
        }
        throw new IllegalArgumentException("Choose a valid " + fieldName + ".");
    }

    private String parsePeriodCode(HttpServletRequest request) {
        String periodCode = Web.parameter(request, "periodCode");
        if (!periodCode.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,31}")) {
            throw new IllegalArgumentException("Choose a valid result period.");
        }
        return periodCode;
    }

    private BigDecimal parseGpa(String value, String fieldName) {
        try {
            BigDecimal number = new BigDecimal(value);
            boolean validScale = number.scale() <= 2;
            boolean inRange = number.compareTo(BigDecimal.ZERO) >= 0 && number.compareTo(MAX_GPA) <= 0;
            if (validScale && inRange) {
                return number;
            }
        } catch (NumberFormatException ex) {
            // Fall through to the error message below.
        }
        throw new IllegalArgumentException(
                fieldName + " must be a number from 0.00 to 4.00 with at most two decimals.");
    }
}
