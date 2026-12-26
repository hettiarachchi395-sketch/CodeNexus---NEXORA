package lk.nexora.assessment.dto;

import java.time.Instant;

/** One row on the student's Assignments page. */
public record StudentAssignmentSummary(
        Long id,
        String title,
        String courseName,
        int totalMarks,
        Instant deadline,
        State state
) {
    public enum State {
        NOT_STARTED,
        DRAFT,
        SUBMITTED,
        CLOSED
    }
}
