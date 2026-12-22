package lk.nexora.assessment.dto;

import java.time.Instant;
import java.util.List;

/** What the instructor may send. Status and instructor are missing on purpose: the server sets them. */
public record QuizRequest(
        Long version,
        String title,
        String courseId,
        Integer timeLimitMinutes,
        Instant deadline,
        List<QuestionRequest> questions
) {
    public record QuestionRequest(
            String text,
            Long topicId,
            Integer marks,
            List<String> options,
            Integer correctOption
    ) {
    }
}
