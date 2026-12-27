package lk.nexora.assessment.dto;

import java.time.Instant;

/** One row on the student's Assignments page. */
public record StudentAssignmentSummary(
        Long id,
        String title,
        String courseName,
        int totalMarks,
        Instant deadline,
        State state,
        Integer earnedMarks
) {
    public enum State {
        NOT_STARTED,
        DRAFT,
        SUBMITTED,
        GRADED,
        CLOSED
    }
}
