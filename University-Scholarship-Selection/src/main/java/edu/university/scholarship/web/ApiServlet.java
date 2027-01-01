package edu.university.scholarship.web;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import edu.university.scholarship.config.RecordConflictException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.Reader;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

// REST API for scholarship records. The resource is students, results, rules, batches, or periods.
//
// GET    /api/students        list (add ?q=text to search students or results)
// GET    /api/students/{id}   one record
// POST   /api/students        create from JSON, answers 201 Created
// PUT    /api/students/{id}   update from JSON
// DELETE /api/students/{id}   delete, answers 204 No Content
//
// Each HTTP method maps to one CRUD operation. Errors are JSON too: {"error": "..."}.
@WebServlet("/api/*")
public class ApiServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(ApiServlet.class.getName());
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final int MAX_BODY_CHARS = 10_000;

    private final RecordsService records = new RecordsService();

    // One API operation. Keeping it in a lambda lets all methods share the error handling in run().
    private interface Action {
        void run(String resource, String id) throws SQLException, IOException;
    }

    // An error with its own HTTP status, such as 404 or 415.
    private static final class ApiException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final int status;

        ApiException(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        run(request, response, (resource, id) -> {
            if (id == null) {
                sendJson(response, 200, records.list(resource, Web.parameter(request, "q")));
            } else {
                sendJson(response, 200, requireRecord(resource, id));
            }
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        run(request, response, (resource, id) -> {
            if (id != null) {
                throw new ApiException(405, "POST creates a new record, so the URL must not contain an ID.");
            }
            String newId = records.add(resource, readJson(request));
            response.setHeader("Location", request.getContextPath() + "/api/" + resource + "/"
                    + URLEncoder.encode(newId, StandardCharsets.UTF_8));
            sendJson(response, 201, records.find(resource, newId));
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        run(request, response, (resource, id) -> {
            requireId(id);
            Map<String, String> fields = readJson(request);
            requireRecord(resource, id);
            String currentId = records.edit(resource, id, fields);
            sendJson(response, 200, records.find(resource, currentId));
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        run(request, response, (resource, id) -> {
            requireId(id);
            requireRecord(resource, id);
            records.delete(resource, id);
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
        });
    }

    // Reads the resource and ID from the URL, runs the action, and turns every failure into a JSON error.
    private void run(HttpServletRequest request, HttpServletResponse response, Action action) throws IOException {
        try {
            String[] path = parsePath(request.getPathInfo());
            if (path == null) {
                throw new ApiException(404,
                        "Unknown address. Use /api/students, /results, /rules, /batches, or /periods.");
            }
            action.run(path[0], path[1]);
        } catch (ApiException ex) {
            sendError(response, ex.status, ex.getMessage());
        } catch (RecordConflictException ex) {
            sendError(response, 409, ex.getMessage());
        } catch (IllegalArgumentException ex) {
            sendError(response, 400, ex.getMessage());
        } catch (SQLException ex) {
            String conflict = Web.conflictMessage(ex);
            if (conflict != null) {
                sendError(response, 409, conflict);
            } else {
                LOGGER.log(Level.SEVERE, "API request failed.", ex);
                sendError(response, 500, "The server could not complete the request.");
            }
        }
    }

    // "/students/DEMO-001" becomes {"students", "DEMO-001"}. The ID is null for "/students".
    // Returns null if the address does not match a resource.
    static String[] parsePath(String pathInfo) {
        if (pathInfo == null) {
            return null;
        }
        String[] parts = pathInfo.split("/");
        if (parts.length < 2 || parts.length > 3 || !RecordsService.isResource(parts[1])) {
            return null;
        }
        return new String[] {parts[1], parts.length == 3 ? parts[2] : null};
    }

    private static Map<String, String> readJson(HttpServletRequest request) throws IOException {
        String type = request.getContentType();
        if (type == null || !type.toLowerCase().startsWith("application/json")) {
            throw new ApiException(415, "Send the record as JSON with Content-Type: application/json.");
        }
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        char[] buffer = new char[MAX_BODY_CHARS + 1];
        int length = 0;
        Reader reader = request.getReader();
        int count;
        while (length < buffer.length && (count = reader.read(buffer, length, buffer.length - length)) != -1) {
            length += count;
        }
        if (length > MAX_BODY_CHARS) {
            throw new ApiException(413, "The JSON body is too large.");
        }
        return parseFields(new String(buffer, 0, length));
    }

    // Turns {"gpa": 3.5, "full_name": "Ali Khan"} into a map of text values for RecordsService.
    static Map<String, String> parseFields(String json) {
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonObject()) {
                throw new IllegalArgumentException("The body must be one JSON object.");
            }
            JsonObject object = root.getAsJsonObject();
            Map<String, String> fields = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                if (!entry.getValue().isJsonPrimitive()) {
                    throw new IllegalArgumentException("Field " + entry.getKey() + " must be text or a number.");
                }
                fields.put(entry.getKey(), entry.getValue().getAsString());
            }
            return fields;
        } catch (JsonParseException ex) {
            throw new IllegalArgumentException("The body is not valid JSON.");
        }
    }

    private Map<String, String> requireRecord(String resource, String id) throws SQLException {
        Map<String, String> record = records.find(resource, id);
        if (record == null) {
            throw new ApiException(404, "No " + RecordsService.nameOf(resource) + " has the ID " + id + ".");
        }
        return record;
    }

    private static void requireId(String id) {
        if (id == null) {
            throw new ApiException(405, "Add the record ID to the URL for PUT and DELETE.");
        }
    }

    static void sendError(HttpServletResponse response, int status, String message) throws IOException {
        sendJson(response, status, Map.of("error", message));
    }

    private static void sendJson(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(GSON.toJson(body));
    }
}
