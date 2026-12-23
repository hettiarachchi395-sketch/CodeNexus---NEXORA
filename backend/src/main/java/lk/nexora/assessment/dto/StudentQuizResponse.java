package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.Quiz;

import java.time.Instant;

/** Quiz information only. Questions are sent only after the student starts an attempt. */
public record StudentQuizResponse(
        Long id,
        String title,
        String courseId,
        Integer timeLimitMinutes,
        Instant deadline,
        int totalMarks,
        int questionCount
) {
    public static StudentQuizResponse from(Quiz quiz) {
        return new StudentQuizResponse(quiz.id, quiz.title, quiz.courseId, quiz.timeLimitMinutes,
                quiz.deadline, quiz.totalMarks(), quiz.questions.size());
    }
}
