package lk.nexora.assessment.dto;

import java.util.List;

/** Contains the correct answers. Only return this for a submitted attempt, to its own student. */
public record ResultResponse(
        Long quizId,
        String title,
        int earnedMarks,
        int totalMarks,
        int percent,
        int correctCount,
        int questionCount,
        int xpAwarded,
        int weakTopicPercent,
        List<TopicScore> topics,
        List<ReviewItem> review
) {
    public record TopicScore(String name, int earnedMarks, int totalMarks, int percent, boolean weak) {
    }

    public record ReviewItem(
            Long id,
            String text,
            String topic,
            Integer marks,
            List<String> options,
            Integer selectedOption,
            Integer correctOption,
            boolean correct
    ) {
    }
}
