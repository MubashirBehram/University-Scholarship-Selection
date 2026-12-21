package edu.university.scholarship.web;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FullNameValidationTest {
    @Test
    public void acceptsNamesWithLettersAndCommonPunctuation() {
        assertTrue(Web.validFullName("Ayesha Demo"));
        assertTrue(Web.validFullName("Amina O'Neil"));
        assertTrue(Web.validFullName("Élodie Test"));
    }

    @Test
    public void rejectsNamesThatContainNumbersOrOnlyDigits() {
        assertFalse(Web.validFullName("12"));
        assertFalse(Web.validFullName("Ayesha2"));
    }

    @Test
    public void rejectsNamesOutsideAllowedLength() {
        assertFalse(Web.validFullName("A"));
        assertFalse(Web.validFullName("A".repeat(121)));
    }
}
