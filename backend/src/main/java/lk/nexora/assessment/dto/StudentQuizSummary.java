package lk.nexora.assessment.dto;

import java.time.Instant;

/** One row on the student's Quizzes page. earnedMarks is empty until submitted. */
public record StudentQuizSummary(
        Long id,
        String title,
        String courseName,
        int questionCount,
        int totalMarks,
        Integer timeLimitMinutes,
        Instant deadline,
        State state,
        Integer earnedMarks
) {
    public enum State {
        NOT_STARTED,
        IN_PROGRESS,
        SUBMITTED,
        CLOSED
    }
}
