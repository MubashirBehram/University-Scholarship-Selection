package edu.university.scholarship.web;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FullNameValidationTest {
    @Test
    public void acceptsNamesWithLettersAndSpaces() {
        assertTrue(Web.validFullName("Ayesha Behram"));
        assertTrue(Web.validFullName("Élodie Martin"));
    }

    @Test
    public void rejectsNamesThatContainNumbersOrOnlyDigits() {
        assertFalse(Web.validFullName("123456789012"));
        assertFalse(Web.validFullName("Ayesha Behram2"));
    }

    @Test
    public void rejectsPunctuationAndExtraSpaces() {
        assertFalse(Web.validFullName("Amina O'Neil Khan"));
        assertFalse(Web.validFullName("Ayesha-Behram Khan"));
        assertFalse(Web.validFullName("Ayesha  Behram"));
        assertFalse(Web.validFullName(null));
    }

    @Test
    public void rejectsNamesOutsideAllowedLength() {
        assertFalse(Web.validFullName("Short Name"));
        assertFalse(Web.validFullName("aa"));
        assertFalse(Web.validFullName("A".repeat(121)));
    }
}
