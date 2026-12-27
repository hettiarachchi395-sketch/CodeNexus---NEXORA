package lk.nexora.assessment.service;

import lk.nexora.assessment.dto.*;
import lk.nexora.assessment.dto.QuizRequest.QuestionRequest;
import lk.nexora.assessment.model.*;
import lk.nexora.assessment.repo.QuizRepo;
import lk.nexora.assessment.repo.TopicRepo;
import lk.nexora.assessment.user.CurrentUserProvider;
import lk.nexora.assessment.user.Role;
import lk.nexora.model.Course;
import lk.nexora.repo.CourseRepo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class QuizService {

    static final int OPTION_COUNT = 4;
    private static final int MAX_TITLE = 200;
    private static final int MAX_QUESTION_TEXT = 2000;
    private static final int MAX_OPTION_TEXT = 500;
    private static final int MAX_QUESTIONS = 100;
    private static final int MAX_MARKS = 1000;
    private static final int MAX_MINUTES = 1440;

    private final QuizRepo quizzes;
    private final TopicRepo topics;
    private final CourseRepo courses;
    private final CurrentUserProvider currentUser;

    public QuizService(QuizRepo quizzes, TopicRepo topics, CourseRepo courses, CurrentUserProvider currentUser) {
        this.quizzes = quizzes;
        this.topics = topics;
        this.courses = courses;
        this.currentUser = currentUser;
    }

    // ---- Instructor ----

    @Transactional(readOnly = true)
    public List<CourseOption> courseOptions() {
        requireRole(Role.INSTRUCTOR);
        return courses.findAll().stream()
                .sorted(Comparator.comparing((Course c) -> c.name))
                .map(c -> new CourseOption(c.id, c.name, topics.findByCourseIdOrderById(c.id).stream()
                        .map(t -> new CourseOption.TopicOption(t.id, t.name))
                        .toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<QuizSummary> myQuizzes() {
        String instructorId = requireRole(Role.INSTRUCTOR);
        Map<String, String> courseNames = courses.findAll().stream()
                .collect(Collectors.toMap(c -> c.id, c -> c.name));
        return quizzes.findByInstructorIdOrderByUpdatedAtDesc(instructorId).stream()
                .map(q -> QuizSummary.from(q, courseNames.getOrDefault(q.courseId, q.courseId)))
                .toList();
    }

    @Transactional(readOnly = true)
    public InstructorQuizResponse getMine(Long id) {
        return InstructorQuizResponse.from(findMine(id));
    }

    @Transactional
    public InstructorQuizResponse create(QuizRequest request) {
        Quiz quiz = new Quiz(requireRole(Role.INSTRUCTOR));
        applyDraft(quiz, request);
        return InstructorQuizResponse.from(quizzes.saveAndFlush(quiz));
    }

    @Transactional
    public InstructorQuizResponse update(Long id, QuizRequest request) {
        Quiz quiz = findMine(id);
        requireDraft(quiz);
        if (!Objects.equals(quiz.version, request.version())) {
            throw new AssessmentException(HttpStatus.CONFLICT,
                    "This quiz was changed somewhere else. Refresh the page and try again.");
        }
        applyDraft(quiz, request);
        quiz.updatedAt = Instant.now();
        return InstructorQuizResponse.from(quizzes.saveAndFlush(quiz));
    }

    @Transactional
    public InstructorQuizResponse publish(Long id) {
        Quiz quiz = findMine(id);
        requireDraft(quiz);
        checkReadyToPublish(quiz);
        Instant now = Instant.now();
        quiz.status = QuizStatus.PUBLISHED;
        quiz.publishedAt = now;
        quiz.updatedAt = now;
        return InstructorQuizResponse.from(quizzes.saveAndFlush(quiz));
    }

    // ---- Student ----

    // TODO: when Enrollment is merged, also check that the student is enrolled in the course.
    @Transactional(readOnly = true)
    public StudentQuizResponse getForStudent(Long id) {
        requireRole(Role.STUDENT);
        return quizzes.findByIdAndStatus(id, QuizStatus.PUBLISHED)
                .map(StudentQuizResponse::from)
                .orElseThrow(QuizService::notFound);
    }

    // ---- Rules ----

    private String requireRole(Role role) {
        var user = currentUser.get();
        if (user.role() != role) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "You are not allowed to do this.");
        }
        return user.id();
    }

    private Quiz findMine(Long id) {
        return quizzes.findByIdAndInstructorId(id, requireRole(Role.INSTRUCTOR))
                .orElseThrow(QuizService::notFound);
    }

    private static void requireDraft(Quiz quiz) {
        if (quiz.status != QuizStatus.DRAFT) {
            throw new AssessmentException(HttpStatus.CONFLICT, "This quiz is already published, so it cannot change.");
        }
    }

    /** A draft may be unfinished, but everything that is filled in must be valid. */
    private void applyDraft(Quiz quiz, QuizRequest request) {
        String title = clean(request.title());
        check(!title.isEmpty(), "Add a quiz title.");
        checkLength(title, MAX_TITLE, "The quiz title");
        check(request.courseId() != null && courses.existsById(request.courseId()), "Choose a course.");
        checkRange(request.timeLimitMinutes(), MAX_MINUTES, "Minutes");

        List<QuestionRequest> items = request.questions() == null ? List.of() : request.questions();
        check(items.size() <= MAX_QUESTIONS, "A quiz can have at most " + MAX_QUESTIONS + " questions.");

        Map<Long, Topic> courseTopics = topics.findByCourseIdOrderById(request.courseId()).stream()
                .collect(Collectors.toMap(t -> t.id, t -> t));
        List<Question> questions = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            questions.add(toQuestion(items.get(i), "Question " + (i + 1), courseTopics));
        }

        quiz.title = title;
        quiz.courseId = request.courseId();
        quiz.timeLimitMinutes = request.timeLimitMinutes();
        quiz.deadline = request.deadline();
        quiz.questions.clear();
        quiz.questions.addAll(questions);
    }

    private static Question toQuestion(QuestionRequest item, String label, Map<Long, Topic> courseTopics) {
        check(item != null, label + " is empty.");
        Question question = new Question();
        question.text = clean(item.text());
        checkLength(question.text, MAX_QUESTION_TEXT, label + " text");

        if (item.topicId() != null) {
            question.topic = courseTopics.get(item.topicId());
            check(question.topic != null, label + " has a topic that is not in this course.");
        }

        checkRange(item.marks(), MAX_MARKS, label + " marks");
        question.marks = item.marks();

        List<String> options = item.options() == null ? List.of() : item.options();
        check(options.size() <= OPTION_COUNT, label + " can have only " + OPTION_COUNT + " answers.");
        for (int i = 0; i < OPTION_COUNT; i++) {
            String option = i < options.size() ? clean(options.get(i)) : "";
            checkLength(option, MAX_OPTION_TEXT, label + " answer " + (i + 1));
            question.options.add(option);
        }

        Integer correct = item.correctOption();
        check(correct == null || (correct >= 0 && correct < OPTION_COUNT), label + " has an unknown correct answer.");
        question.correctOption = correct;
        return question;
    }

    private static void checkReadyToPublish(Quiz quiz) {
        check(quiz.timeLimitMinutes != null, "Set how many minutes students get.");
        check(quiz.deadline != null, "Set a deadline before you publish.");
        check(quiz.deadline.isAfter(Instant.now()), "The deadline must be in the future.");
        check(!quiz.questions.isEmpty(), "Add at least one question.");
        for (int i = 0; i < quiz.questions.size(); i++) {
            Question q = quiz.questions.get(i);
            String label = "Question " + (i + 1);
            check(!q.text.isEmpty(), label + " needs text.");
            check(q.topic != null, label + " needs a topic.");
            check(q.marks != null, label + " needs marks.");
            check(q.options.size() == OPTION_COUNT && q.options.stream().noneMatch(String::isEmpty),
                    label + " needs " + OPTION_COUNT + " answers.");
            check(q.correctOption != null, label + " needs a correct answer.");
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static void checkLength(String value, int max, String label) {
        check(value.length() <= max, label + " can have at most " + max + " characters.");
    }

    private static void checkRange(Integer value, int max, String label) {
        check(value == null || (value >= 1 && value <= max), label + " must be between 1 and " + max + ".");
    }

    private static void check(boolean valid, String message) {
        if (!valid) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private static AssessmentException notFound() {
        return new AssessmentException(HttpStatus.NOT_FOUND, "Quiz not found.");
    }
}
