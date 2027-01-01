package edu.university.scholarship.workflow;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Strategy pattern implementation: picks the top N eligible students per batch
// and keeps anyone tied at the cutoff GPA for staff review.
public final class TopNPerBatchStrategy implements ScholarshipSelectionStrategy {

    @Override
    public List<RankedStudent> rank(List<RankedStudent> students, int slots, BigDecimal minimumGpa) {
        if (slots <= 0) {
            return new ArrayList<>();
        }

        // Step 1: Keep only students whose GPA meets the minimum requirement.
        List<RankedStudent> eligible = new ArrayList<>();
        for (RankedStudent student : students) {
            if (student.gpa().compareTo(minimumGpa) >= 0) {
                eligible.add(student);
            }
        }

        // Step 2: Sort highest GPA first; break equal-GPA ties by student ID.
        eligible.sort(Comparator.comparing(RankedStudent::gpa)
                .reversed()
                .thenComparing(RankedStudent::studentId));

        // Step 3: Find the cutoff GPA (the GPA of the student in the last slot). It is a tie only if the
        // next student, who has no slot, has the same GPA.
        BigDecimal tiedGpa = null;
        if (eligible.size() > slots) {
            BigDecimal cutoffGpa = eligible.get(slots - 1).gpa();
            if (eligible.get(slots).gpa().compareTo(cutoffGpa) == 0) {
                tiedGpa = cutoffGpa;
            }
        }

        // Step 4: Build the ranked list with rank number, cutoff-tie, and proposed flags.
        List<RankedStudent> ranked = new ArrayList<>();
        for (int i = 0; i < eligible.size(); i++) {
            RankedStudent student = eligible.get(i);
            boolean tieAtCutoff = tiedGpa != null && student.gpa().compareTo(tiedGpa) == 0;
            boolean proposed = (i < slots) || tieAtCutoff;

            ranked.add(new RankedStudent(
                    student.studentId(),
                    student.batchId(),
                    student.batchName(),
                    student.fullName(),
                    student.email(),
                    student.gpa(),
                    i + 1,
                    tieAtCutoff,
                    proposed));
        }

        return ranked;
    }
}
