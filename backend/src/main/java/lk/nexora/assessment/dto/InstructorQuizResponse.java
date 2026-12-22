package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.Question;
import lk.nexora.assessment.model.Quiz;
import lk.nexora.assessment.model.QuizStatus;

import java.time.Instant;
import java.util.List;

/** Contains the correct answers. Only return this to the instructor who owns the quiz. */
public record InstructorQuizResponse(
        Long id,
        Long version,
        String title,
        String courseId,
        Integer timeLimitMinutes,
        Instant deadline,
        QuizStatus status,
        Instant publishedAt,
        int totalMarks,
        List<QuestionItem> questions
) {
    public record QuestionItem(
            Long id,
            String text,
            Long topicId,
            Integer marks,
            List<String> options,
            Integer correctOption
    ) {
        static QuestionItem from(Question q) {
            return new QuestionItem(q.id, q.text, q.topic == null ? null : q.topic.id,
                    q.marks, List.copyOf(q.options), q.correctOption);
        }
    }

    public static InstructorQuizResponse from(Quiz quiz) {
        return new InstructorQuizResponse(quiz.id, quiz.version, quiz.title, quiz.courseId,
                quiz.timeLimitMinutes, quiz.deadline, quiz.status, quiz.publishedAt, quiz.totalMarks(),
                quiz.questions.stream().map(QuestionItem::from).toList());
    }
}
