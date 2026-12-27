package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.CodeLanguage;
import lk.nexora.assessment.model.SubmissionStatus;

import java.time.Instant;
import java.util.List;

/** The brief and this student's own work. "work" is empty until something is saved. */
public record StudentAssignmentResponse(
        Long id,
        String title,
        String courseName,
        String instructions,
        Instant deadline,
        int totalMarks,
        boolean needsCode,
        CodeLanguage codeLanguage,
        boolean needsExplanation,
        boolean needsMedia,
        List<PartItem> parts,
        boolean open,
        Work work
) {
    public record PartItem(String name, String description, Integer marks) {
    }

    public record Work(
            SubmissionStatus status,
            String code,
            String explanation,
            SubmissionResponse.MediaInfo media,
            Instant submittedAt,
            /** Only a published grade for exactly this work. */
            Grade grade,
            /** A published grade was hidden because the student submitted again. */
            boolean regrading
    ) {
    }

    public record Grade(List<GradedPart> parts, int total, String feedback) {
    }

    public record GradedPart(String name, Integer earned, Integer marks) {
    }
}
