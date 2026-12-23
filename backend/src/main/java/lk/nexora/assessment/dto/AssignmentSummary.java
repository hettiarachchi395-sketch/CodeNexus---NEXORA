package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.Assignment;
import lk.nexora.assessment.model.AssignmentStatus;

import java.time.Instant;

public record AssignmentSummary(
        Long id,
        String title,
        String courseName,
        AssignmentStatus status,
        int partCount,
        int totalMarks,
        Instant deadline
) {
    public static AssignmentSummary from(Assignment assignment, String courseName) {
        return new AssignmentSummary(assignment.id, assignment.title, courseName, assignment.status,
                assignment.parts.size(), assignment.totalMarks(), assignment.deadline);
    }
}
