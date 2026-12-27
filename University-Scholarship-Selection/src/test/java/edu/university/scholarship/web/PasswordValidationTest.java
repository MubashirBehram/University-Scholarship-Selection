package edu.university.scholarship.web;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordValidationTest {
    @Test
    public void acceptsPasswordWithRequiredCharacterTypesAndLength() {
        assertTrue(Web.validPassword("Scholarship1!"));
    }

    @Test
    public void rejectsPasswordThatIsTooShort() {
        assertFalse(Web.validPassword("Short1!"));
    }

    @Test
    public void rejectsPasswordWithoutUppercaseLetter() {
        assertFalse(Web.validPassword("scholarship1!"));
    }

    @Test
    public void rejectsPasswordWithoutNumber() {
        assertFalse(Web.validPassword("Scholarship!!"));
    }

    @Test
    public void rejectsPasswordWithoutSymbol() {
        assertFalse(Web.validPassword("Scholarship12"));
    }

    @Test
    public void enforcesMinimumStaffEmailLength() {
        assertTrue(Web.validStaffEmail("staff@uni.edu"));
        assertFalse(Web.validStaffEmail("a@b.co"));
        assertFalse(Web.validStaffEmail("not-an-email"));
    }
}
