package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.CodeLanguage;

import java.time.Instant;
import java.util.List;

/** What the instructor may send. Status, instructor and total marks are missing on purpose: the server sets them. */
public record AssignmentRequest(
        Long version,
        String title,
        String courseId,
        String instructions,
        Instant deadline,
        boolean needsCode,
        CodeLanguage codeLanguage,
        boolean needsExplanation,
        boolean needsMedia,
        List<PartRequest> parts
) {
    public record PartRequest(String name, String description, Integer marks) {
    }
}
