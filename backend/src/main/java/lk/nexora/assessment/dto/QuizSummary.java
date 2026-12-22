package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.Quiz;
import lk.nexora.assessment.model.QuizStatus;

import java.time.Instant;

public record QuizSummary(
        Long id,
        String title,
        String courseName,
        QuizStatus status,
        int questionCount,
        int totalMarks,
        Instant deadline
) {
    public static QuizSummary from(Quiz quiz, String courseName) {
        return new QuizSummary(quiz.id, quiz.title, courseName, quiz.status,
                quiz.questions.size(), quiz.totalMarks(), quiz.deadline);
    }
}
