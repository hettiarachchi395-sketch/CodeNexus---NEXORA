package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.Question;
import lk.nexora.assessment.model.Quiz;

import java.time.Instant;
import java.util.List;

/** Safe for students. Never add the correct answer here. */
public record StudentQuizResponse(
        Long id,
        String title,
        String courseId,
        Integer timeLimitMinutes,
        Instant deadline,
        int totalMarks,
        List<QuestionItem> questions
) {
    public record QuestionItem(Long id, String text, String topic, Integer marks, List<String> options) {
        static QuestionItem from(Question q) {
            return new QuestionItem(q.id, q.text, q.topic.name, q.marks, List.copyOf(q.options));
        }
    }

    public static StudentQuizResponse from(Quiz quiz) {
        return new StudentQuizResponse(quiz.id, quiz.title, quiz.courseId, quiz.timeLimitMinutes,
                quiz.deadline, quiz.totalMarks(), quiz.questions.stream().map(QuestionItem::from).toList());
    }
}
