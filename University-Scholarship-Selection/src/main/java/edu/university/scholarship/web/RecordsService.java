package edu.university.scholarship.web;

import edu.university.scholarship.config.ScholarshipRecordsDao;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Validates and saves scholarship records. Both the Manage Records page and the REST API use this
// class, so the same rules apply whether a record comes from a form or from JSON.
public final class RecordsService {
    // Resource name (used in page tabs and API URLs) and the word shown to staff.
    private static final Map<String, String> NAMES = Map.of(
            "students", "student",
            "results", "result",
            "rules", "scholarship rule",
            "batches", "batch",
            "periods", "result period");

    private final ScholarshipRecordsDao dao = new ScholarshipRecordsDao();

    public static boolean isResource(String resource) {
        return NAMES.containsKey(resource);
    }

    public static String nameOf(String resource) {
        return NAMES.get(resource);
    }

    // The search text is used for students and results only.
    public List<Map<String, String>> list(String resource, String search) throws SQLException {
        return switch (resource) {
            case "students" -> dao.findStudents(search);
            case "results" -> dao.findResults(search);
            case "rules" -> dao.findRules();
            case "batches" -> dao.findBatches();
            default -> dao.findPeriods();
        };
    }

    // Returns null if the record does not exist.
    public Map<String, String> find(String resource, String id) throws SQLException {
        return switch (resource) {
            case "students" -> dao.findStudent(RecordValidator.studentId(id));
            case "results" -> dao.findResult(RecordValidator.id(id, "result"));
            case "rules" -> dao.findRule(RecordValidator.id(id, "scholarship rule"));
            case "batches" -> dao.findBatch(RecordValidator.id(id, "batch"));
            default -> dao.findPeriod(RecordValidator.periodCode(id));
        };
    }

    // Saves a new record and returns its ID.
    public String add(String resource, Map<String, String> fields) throws SQLException {
        switch (resource) {
            case "students" -> {
                String studentId = RecordValidator.studentId(text(fields, "student_id"));
                dao.addStudentResult(
                        studentId,
                        RecordValidator.id(text(fields, "batch_id"), "batch"),
                        RecordValidator.studentName(text(fields, "full_name")),
                        email(fields),
                        RecordValidator.periodCode(text(fields, "period_code")),
                        RecordValidator.gpa(text(fields, "gpa"), "GPA"));
                return studentId;
            }
            case "results" -> {
                return String.valueOf(dao.addResult(
                        RecordValidator.studentId(text(fields, "student_id")),
                        RecordValidator.periodCode(text(fields, "period_code")),
                        RecordValidator.gpa(text(fields, "gpa"), "GPA")));
            }
            case "rules" -> {
                return String.valueOf(dao.addRule(
                        RecordValidator.id(text(fields, "batch_id"), "batch"),
                        RecordValidator.periodCode(text(fields, "period_code")),
                        RecordValidator.slots(text(fields, "slots_per_batch")),
                        RecordValidator.gpa(text(fields, "minimum_gpa"), "Minimum GPA")));
            }
            case "batches" -> {
                return String.valueOf(dao.addBatch(
                        RecordValidator.batchName(text(fields, "batch_name")),
                        RecordValidator.programName(text(fields, "program_name"))));
            }
            default -> {
                String periodCode = RecordValidator.periodCode(text(fields, "period_code"));
                dao.addPeriod(periodCode);
                return periodCode;
            }
        }
    }

    // Updates a record and returns its ID, which changes only when a result period is renamed.
    public String edit(String resource, String id, Map<String, String> fields) throws SQLException {
        switch (resource) {
            case "students" -> dao.updateStudent(
                    RecordValidator.studentId(id),
                    RecordValidator.id(text(fields, "batch_id"), "batch"),
                    RecordValidator.studentName(text(fields, "full_name")),
                    email(fields));
            case "results" -> dao.updateResult(
                    RecordValidator.id(id, "result"),
                    RecordValidator.gpa(text(fields, "gpa"), "GPA"));
            case "rules" -> dao.updateRule(
                    RecordValidator.id(id, "scholarship rule"),
                    RecordValidator.slots(text(fields, "slots_per_batch")),
                    RecordValidator.gpa(text(fields, "minimum_gpa"), "Minimum GPA"));
            case "batches" -> dao.updateBatch(
                    RecordValidator.id(id, "batch"),
                    RecordValidator.batchName(text(fields, "batch_name")),
                    RecordValidator.programName(text(fields, "program_name")));
            default -> {
                String newCode = RecordValidator.periodCode(text(fields, "period_code"));
                dao.renamePeriod(RecordValidator.periodCode(id), newCode);
                return newCode;
            }
        }
        return id;
    }

    public void delete(String resource, String id) throws SQLException {
        switch (resource) {
            case "students" -> dao.deleteStudent(RecordValidator.studentId(id));
            case "results" -> dao.deleteResult(RecordValidator.id(id, "result"));
            case "rules" -> dao.deleteRule(RecordValidator.id(id, "scholarship rule"));
            case "batches" -> dao.deleteBatch(RecordValidator.id(id, "batch"));
            default -> dao.deletePeriod(RecordValidator.periodCode(id));
        }
    }

    private static String text(Map<String, String> fields, String name) {
        String value = fields.get(name);
        return value == null ? "" : value.trim();
    }

    private static String email(Map<String, String> fields) {
        return RecordValidator.email(text(fields, "email").toLowerCase(Locale.ROOT));
    }
}
