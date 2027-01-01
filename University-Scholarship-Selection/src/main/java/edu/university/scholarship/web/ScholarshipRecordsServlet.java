package edu.university.scholarship.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

// Handles the Manage Records page (/staff/records): list, add, edit, and delete for
// students, results, scholarship rules, batches, and result periods.
//
// GET  ?view=students            shows the list and an empty "add" form
// GET  ?view=students&edit=ID    shows the list and the form filled in for that record
// POST view, action, ...         action is add, edit, or delete
@WebServlet("/staff/records")
public class ScholarshipRecordsServlet extends HttpServlet {
    private final RecordsService records = new RecordsService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String view = readView(request);
        Map<String, String> form = new HashMap<>();
        String editId = Web.parameter(request, "edit");
        try {
            if (!editId.isEmpty()) {
                Map<String, String> record = records.find(view, editId);
                if (record == null) {
                    throw new IllegalArgumentException("That record no longer exists.");
                }
                form = record;
                // "edit_id" tells records.jsp that the form is in edit mode.
                form.put("edit_id", editId);
            }
        } catch (IllegalArgumentException ex) {
            Web.flash(request, "error", ex.getMessage());
        } catch (SQLException ex) {
            throw new ServletException("Unable to load the record. Check the database.", ex);
        }
        showPage(request, response, view, form);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. Check CSRF token.
        if (!Web.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your form expired. Please try again.");
            return;
        }

        // 2. Run the submitted action for the current tab.
        String view = readView(request);
        String action = Web.parameter(request, "action");
        Map<String, String> fields = readFields(request);
        try {
            String done = switch (action) {
                case "add" -> {
                    records.add(view, fields);
                    yield "added";
                }
                case "edit" -> {
                    records.edit(view, Web.parameter(request, "edit_id"), fields);
                    yield "updated";
                }
                case "delete" -> {
                    records.delete(view, Web.parameter(request, "delete_id"));
                    yield "deleted";
                }
                default -> throw new IllegalArgumentException("Choose a valid records action.");
            };
            Web.flash(request, "success", "The " + RecordsService.nameOf(view) + " was " + done + ".");
            response.sendRedirect(request.getContextPath() + "/staff/records?view=" + view);
        } catch (IllegalArgumentException ex) {
            showError(request, response, view, action, ex.getMessage());
        } catch (SQLException ex) {
            String conflict = Web.conflictMessage(ex);
            if (conflict == null) {
                throw new ServletException("Unable to save the scholarship record. Check the database.", ex);
            }
            showError(request, response, view, action, conflict);
        }
    }

    // Shows the page again with the error and, for add and edit, everything the user typed.
    private void showError(HttpServletRequest request, HttpServletResponse response,
            String view, String action, String message) throws ServletException, IOException {
        Web.flash(request, "error", message);
        showPage(request, response, view, "delete".equals(action) ? new HashMap<>() : readFields(request));
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response,
            String view, Map<String, String> form) throws ServletException, IOException {
        String search = Web.parameter(request, "q");
        try {
            // The forms need batches and periods for their drop-down lists on every tab.
            request.setAttribute("batches", records.list("batches", ""));
            request.setAttribute("periods", records.list("periods", ""));
            request.setAttribute(view, records.list(view, search));
        } catch (SQLException ex) {
            throw new ServletException("Unable to load the scholarship records. Check the database.", ex);
        }
        request.setAttribute("view", view);
        request.setAttribute("search", search);
        request.setAttribute("form", form);
        request.setAttribute("csrfToken", Web.csrfToken(request.getSession()));
        Web.consumeFlash(request);
        request.getRequestDispatcher("/WEB-INF/views/staff/records.jsp").forward(request, response);
    }

    private Map<String, String> readFields(HttpServletRequest request) {
        Map<String, String> fields = new HashMap<>();
        for (String name : request.getParameterMap().keySet()) {
            fields.put(name, Web.parameter(request, name));
        }
        return fields;
    }

    private String readView(HttpServletRequest request) {
        String view = Web.parameter(request, "view");
        return RecordsService.isResource(view) ? view : "students";
    }
}
