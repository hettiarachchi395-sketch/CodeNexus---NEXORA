package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.AttemptStatus;

import java.util.List;

/**
 * While the quiz is running: questions and seconds left. After submit: only the result.
 * Never add the correct answer to QuestionItem.
 */
public record AttemptResponse(
        Long quizId,
        String title,
        String courseName,
        AttemptStatus status,
        long remainingSeconds,
        List<QuestionItem> questions,
        ResultResponse result
) {
    public record QuestionItem(
            Long id,
            String text,
            String topic,
            Integer marks,
            List<String> options,
            Integer selectedOption,
            boolean markedForReview
    ) {
    }
}
