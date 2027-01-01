package edu.university.scholarship.workflow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.Test;

public class TopNPerBatchStrategyTest {
    private final TopNPerBatchStrategy strategy = new TopNPerBatchStrategy();

    @Test
    public void ranksEligibleStudentsAndIncludesTiesAtTheCutoff() {
        List<RankedStudent> result = strategy.rank(List.of(
                student("S3", "3.60"),
                student("S4", "2.90"),
                student("S2", "3.60"),
                student("S1", "3.90")), 2, new BigDecimal("3.00"));

        assertEquals(3, result.size());
        assertEquals("S1", result.get(0).studentId());
        assertEquals("S2", result.get(1).studentId());
        assertEquals("S3", result.get(2).studentId());
        assertEquals(1, result.get(0).rank());
        assertEquals(2, result.get(1).rank());
        assertEquals(3, result.get(2).rank());
        assertTrue(result.get(0).proposed());
        assertTrue(result.get(1).proposed());
        assertTrue(result.get(2).proposed());
        assertFalse(result.get(0).tieAtCutoff());
        assertTrue(result.get(1).tieAtCutoff());
        assertTrue(result.get(2).tieAtCutoff());
    }

    @Test
    public void proposesAllEligibleStudentsWhenThereAreFewerThanAvailableSlots() {
        List<RankedStudent> result = strategy.rank(
                List.of(student("S1", "3.20"), student("S2", "2.90")),
                3,
                new BigDecimal("3.00"));

        assertEquals(1, result.size());
        assertTrue(result.get(0).proposed());
        assertFalse(result.get(0).tieAtCutoff());
    }

    @Test
    public void returnsNoCandidatesWhenNobodyMeetsMinimumGpa() {
        List<RankedStudent> result = strategy.rank(
                List.of(student("S1", "2.99")),
                1,
                new BigDecimal("3.00"));

        assertTrue(result.isEmpty());
    }

    @Test
    public void doesNotReportATieWhenOnlyOneStudentIsAtTheCutoff() {
        List<RankedStudent> result = strategy.rank(
                List.of(student("S1", "3.90"), student("S2", "3.50")), 1, new BigDecimal("3.00"));

        assertTrue(result.get(0).proposed());
        assertFalse(result.get(0).tieAtCutoff());
        assertFalse(result.get(1).proposed());
    }

    private RankedStudent student(String id, String gpa) {
        return new RankedStudent(id, 1, "Batch A", id, id + "@example.edu",
                new BigDecimal(gpa), 0, false, false);
    }
}
