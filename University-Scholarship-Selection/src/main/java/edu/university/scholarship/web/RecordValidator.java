package edu.university.scholarship.web;

import java.math.BigDecimal;

// Validation rules for the Manage Records forms. Each method returns the clean value,
// or throws IllegalArgumentException with a message that is safe to show to staff.
public final class RecordValidator {
    public static final int MIN_SLOTS = 1;
    public static final int MAX_SLOTS = 100;
    public static final BigDecimal MAX_GPA = new BigDecimal("4.00");

    private RecordValidator() {
    }

    public static String studentId(String value) {
        if (value == null || !value.matches("[A-Za-z0-9-]{2,32}")) {
            throw new IllegalArgumentException("Student ID must be 2-32 letters, numbers, or hyphens.");
        }
        return value;
    }

    public static String studentName(String value) {
        if (!Web.validName(value, 2)) {
            throw new IllegalArgumentException("Student name must be 2-120 characters, using letters and single spaces only.");
        }
        return value;
    }

    public static String email(String value) {
        if (!Web.validEmail(value)) {
            throw new IllegalArgumentException("Enter a valid student email address.");
        }
        return value;
    }

    public static String batchName(String value) {
        if (value == null || !value.matches("[A-Za-z0-9][A-Za-z0-9._-]{1,79}")) {
            throw new IllegalArgumentException("Batch name must be 2-80 letters, numbers, dots, underscores, or hyphens.");
        }
        return value;
    }

    public static String programName(String value) {
        if (value == null || value.length() < 2 || value.length() > 120) {
            throw new IllegalArgumentException("Program name must be 2-120 characters.");
        }
        return value;
    }

    public static String periodCode(String value) {
        if (value == null || !value.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,31}")) {
            throw new IllegalArgumentException("Result period must be 1-32 letters, numbers, dots, underscores, or hyphens.");
        }
        return value;
    }

    // Reads a database ID sent by a form, such as a batch, result, or rule ID.
    public static long id(String value, String fieldName) {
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

    public static int slots(String value) {
        try {
            int number = Integer.parseInt(value);
            if (number >= MIN_SLOTS && number <= MAX_SLOTS) {
                return number;
            }
        } catch (NumberFormatException ex) {
            // Fall through to the error message below.
        }
        throw new IllegalArgumentException(
                "Scholarship slots must be a whole number from " + MIN_SLOTS + " to " + MAX_SLOTS + ".");
    }

    public static BigDecimal gpa(String value, String fieldName) {
        if (value != null && value.matches("\\d{1,3}(\\.\\d{1,2})?|\\.\\d{1,2}")) {
            BigDecimal number = new BigDecimal(value);
            if (number.compareTo(MAX_GPA) <= 0) {
                return number;
            }
        }
        throw new IllegalArgumentException(
                fieldName + " must be a number from 0.00 to 4.00 with at most two decimals.");
    }
}
