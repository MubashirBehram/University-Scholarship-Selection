package edu.university.scholarship.security;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordUtilTest {
    private static final String PASSWORD = "Scholarship1!";

    @Test
    public void verifiesOnlyTheRightPassword() {
        String stored = PasswordUtil.hash(PASSWORD.toCharArray());
        assertTrue(PasswordUtil.verify(PASSWORD.toCharArray(), stored));
        assertFalse(PasswordUtil.verify("Scholarship2!".toCharArray(), stored));
    }

    @Test
    public void hidesThePasswordAndUsesADifferentSaltEachTime() {
        String first = PasswordUtil.hash(PASSWORD.toCharArray());
        assertFalse(first.contains(PASSWORD));
        assertNotEquals(first, PasswordUtil.hash(PASSWORD.toCharArray()));
    }

    @Test
    public void rejectsDamagedStoredValues() {
        for (String stored : new String[] {"", "plain", "1:AA==:AA==", "abc:AA==:AA==", "210000:???:AA=="}) {
            assertFalse(PasswordUtil.verify(PASSWORD.toCharArray(), stored));
        }
    }
}
