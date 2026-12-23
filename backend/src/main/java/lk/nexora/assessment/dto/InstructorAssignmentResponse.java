package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.Assignment;
import lk.nexora.assessment.model.AssignmentPart;
import lk.nexora.assessment.model.AssignmentStatus;
import lk.nexora.assessment.model.CodeLanguage;

import java.time.Instant;
import java.util.List;

public record InstructorAssignmentResponse(
        Long id,
        Long version,
        String title,
        String courseId,
        String instructions,
        Instant deadline,
        boolean needsCode,
        CodeLanguage codeLanguage,
        boolean needsExplanation,
        boolean needsMedia,
        AssignmentStatus status,
        Instant publishedAt,
        int totalMarks,
        List<PartItem> parts
) {
    public record PartItem(Long id, String name, String description, Integer marks) {
        static PartItem from(AssignmentPart p) {
            return new PartItem(p.id, p.name, p.description, p.marks);
        }
    }

    public static InstructorAssignmentResponse from(Assignment a) {
        return new InstructorAssignmentResponse(a.id, a.version, a.title, a.courseId, a.instructions,
                a.deadline, a.needsCode, a.codeLanguage, a.needsExplanation, a.needsMedia, a.status,
                a.publishedAt, a.totalMarks(), a.parts.stream().map(PartItem::from).toList());
    }
}
