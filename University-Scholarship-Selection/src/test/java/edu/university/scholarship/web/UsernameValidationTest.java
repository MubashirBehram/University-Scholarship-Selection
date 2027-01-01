package edu.university.scholarship.web;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UsernameValidationTest {
    @Test
    public void acceptsLettersTogetherWithNumbers() {
        assertTrue(Web.validUsername("ayesha24"));
        assertTrue(Web.validUsername("24ayesha"));
        assertTrue(Web.validUsername("abc1"));
    }

    @Test
    public void rejectsLettersOnlyOrNumbersOnly() {
        assertFalse(Web.validUsername("ayesha"));
        assertFalse(Web.validUsername("123456"));
    }

    @Test
    public void rejectsSymbolsSpacesAndWrongLength() {
        for (String value : new String[] {"ayesha_24", "ayesha 24", "ab1", "a1".repeat(16), "", null}) {
            assertFalse(Web.validUsername(value));
        }
    }
}
