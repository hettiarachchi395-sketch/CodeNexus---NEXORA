package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.Grade;
import lk.nexora.assessment.model.Submission;

import java.util.Map;

/** One grade, as the assignment's instructor sees it. */
public record GradeResponse(
        Long version,
        State state,
        Map<Long, Integer> marks,
        int total,
        String feedback
) {
    public enum State {
        WAITING,
        DRAFT,
        PUBLISHED,
        /** The student submitted again after this grade was saved. */
        WORK_CHANGED
    }

    public static State state(Grade grade, Submission submission) {
        if (grade == null) {
            return State.WAITING;
        }
        if (!grade.isFor(submission)) {
            return State.WORK_CHANGED;
        }
        return State.valueOf(grade.status.name());
    }

    public static GradeResponse from(Grade grade, Submission submission) {
        return new GradeResponse(grade.version, state(grade, submission), Map.copyOf(grade.marks), grade.total(),
                grade.feedback);
    }
}
