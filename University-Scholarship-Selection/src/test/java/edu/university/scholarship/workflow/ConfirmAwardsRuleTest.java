package edu.university.scholarship.workflow;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

// Awards may be confirmed only once per result period. Without this rule students can be paid twice.
public class ConfirmAwardsRuleTest {
    @Test
    public void allowsPendingRunForImportedPeriod() {
        ScholarshipSelectionFacade.requireConfirmable("REVIEW_PENDING", "IMPORTED", "2026-SPRING");
    }

    @Test
    public void rejectsSecondRunAfterPeriodIsReleased() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ScholarshipSelectionFacade.requireConfirmable("REVIEW_PENDING", "RELEASED", "2026-SPRING"));
        assertTrue(error.getMessage().contains("2026-SPRING"));
    }

    @Test
    public void rejectsRunThatIsAlreadyConfirmed() {
        assertThrows(IllegalArgumentException.class,
                () -> ScholarshipSelectionFacade.requireConfirmable("CONFIRMED", "RELEASED", "2026-SPRING"));
    }
}
