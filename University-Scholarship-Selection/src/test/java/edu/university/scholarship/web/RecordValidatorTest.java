package edu.university.scholarship.web;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.math.BigDecimal;
import org.junit.Test;

public class RecordValidatorTest {
    @Test
    public void acceptsGpaFromZeroToFour() {
        assertEquals(new BigDecimal("0"), RecordValidator.gpa("0", "GPA"));
        assertEquals(new BigDecimal("3.75"), RecordValidator.gpa("3.75", "GPA"));
        assertEquals(new BigDecimal("4.00"), RecordValidator.gpa("4.00", "GPA"));
    }

    @Test
    public void rejectsInvalidGpa() {
        for (String value : new String[] {"4.01", "-1", "3.123", "abc", "1e0", "", null}) {
            assertThrows(IllegalArgumentException.class, () -> RecordValidator.gpa(value, "GPA"));
        }
    }

    @Test
    public void acceptsSlotsOnlyFromOneToOneHundred() {
        assertEquals(1, RecordValidator.slots("1"));
        assertEquals(100, RecordValidator.slots("100"));
        for (String value : new String[] {"0", "101", "1.5", "", null}) {
            assertThrows(IllegalArgumentException.class, () -> RecordValidator.slots(value));
        }
    }

    @Test
    public void checksStudentId() {
        assertEquals("F24-BSSE-021", RecordValidator.studentId("F24-BSSE-021"));
        for (String value : new String[] {"A", "has space", "x' OR '1'='1", "", null}) {
            assertThrows(IllegalArgumentException.class, () -> RecordValidator.studentId(value));
        }
    }

    @Test
    public void checksStudentNameAndEmail() {
        assertEquals("Ali Khan", RecordValidator.studentName("Ali Khan"));
        assertThrows(IllegalArgumentException.class, () -> RecordValidator.studentName("Ali Khan2"));
        assertEquals("ali@example.edu", RecordValidator.email("ali@example.edu"));
        assertThrows(IllegalArgumentException.class, () -> RecordValidator.email("ali@example"));
    }

    @Test
    public void checksBatchAndPeriodFields() {
        assertEquals("BSSE-2026", RecordValidator.batchName("BSSE-2026"));
        assertThrows(IllegalArgumentException.class, () -> RecordValidator.batchName("-BSSE"));
        assertThrows(IllegalArgumentException.class, () -> RecordValidator.programName("X"));
        assertEquals("2026-FALL", RecordValidator.periodCode("2026-FALL"));
        assertThrows(IllegalArgumentException.class, () -> RecordValidator.periodCode("2026 FALL"));
    }

    @Test
    public void acceptsOnlyPositiveIds() {
        assertEquals(7L, RecordValidator.id("7", "batch"));
        for (String value : new String[] {"0", "-3", "seven", "", null}) {
            assertThrows(IllegalArgumentException.class, () -> RecordValidator.id(value, "batch"));
        }
    }
}
