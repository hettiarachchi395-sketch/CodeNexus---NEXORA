package lk.nexora.assessment.service;

import lk.nexora.assessment.dto.*;
import lk.nexora.assessment.dto.StudentQuizSummary.State;
import lk.nexora.assessment.model.*;
import lk.nexora.assessment.repo.AttemptRepo;
import lk.nexora.assessment.repo.QuizRepo;
import lk.nexora.assessment.user.CurrentUserProvider;
import lk.nexora.assessment.user.Role;
import lk.nexora.model.Course;
import lk.nexora.repo.CourseRepo;
import lk.nexora.service.LeaderboardService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Taking a quiz: the server keeps the time, the answers and the marks. */
@Service
public class AttemptService {

    /** Extra time after the limit, so an answer sent on a slow network is not lost. */
    static final Duration GRACE = Duration.ofSeconds(5);

    private final AttemptRepo attempts;
    private final QuizRepo quizzes;
    private final CourseRepo courses;
    private final CurrentUserProvider currentUser;
    private final LeaderboardService leaderboard;
    private final TransactionTemplate transaction;
    private final int weakTopicPercent;

    public AttemptService(AttemptRepo attempts, QuizRepo quizzes, CourseRepo courses,
                          CurrentUserProvider currentUser, LeaderboardService leaderboard,
                          TransactionTemplate transaction,
                          @Value("${assessment.weak-topic-percent:50}") int weakTopicPercent) {
        this.attempts = attempts;
        this.quizzes = quizzes;
        this.courses = courses;
        this.currentUser = currentUser;
        this.leaderboard = leaderboard;
        this.transaction = transaction;
        this.weakTopicPercent = weakTopicPercent;
    }

    // TODO: when Enrollment is merged, show and start only quizzes of the student's courses.
    public List<StudentQuizSummary> list() {
        String studentId = requireStudent();
        submitOverdue(studentId);
        return transaction.execute(status -> summaries(studentId));
    }

    /** Marks per course and topic, added up over this student's submitted quizzes. */
    public TopicScoresResponse topicScores() {
        String studentId = requireStudent();
        submitOverdue(studentId);
        return transaction.execute(status -> scoresByTopic(studentId));
    }

    /** Submits attempts whose time ran out. Each one is locked in its own new transaction. */
    private void submitOverdue(String studentId) {
        for (Attempt attempt : attempts.findByStudentId(studentId)) {
            if (isOverdue(attempt, Instant.now()) && quizzes.existsById(attempt.quizId)) {
                get(attempt.quizId, studentId);
            }
        }
    }

    private TopicScoresResponse scoresByTopic(String studentId) {
        Map<String, Map<Long, int[]>> byCourse = new HashMap<>(); // course -> topic id -> {earned, total}
        Map<Long, String> topicNames = new HashMap<>();
        for (Attempt attempt : attempts.findByStudentId(studentId)) {
            if (attempt.status != AttemptStatus.SUBMITTED) {
                continue;
            }
            Quiz quiz = quizzes.findById(attempt.quizId).orElse(null);
            if (quiz == null) {
                continue;
            }
            Map<Long, Integer> chosen = chosenOptions(attempt);
            Map<Long, int[]> topics = byCourse.computeIfAbsent(quiz.courseId, id -> new TreeMap<>());
            for (Question question : quiz.questions) {
                topicNames.put(question.topic.id, question.topic.name);
                addMarks(topics, question.topic.id, question, isCorrect(question, chosen.get(question.id)));
            }
        }

        Map<String, String> courseNames = courses.findAll().stream()
                .collect(Collectors.toMap(c -> c.id, c -> c.name));
        List<TopicScoresResponse.CourseScores> result = byCourse.entrySet().stream()
                .map(course -> new TopicScoresResponse.CourseScores(course.getKey(),
                        courseNames.getOrDefault(course.getKey(), course.getKey()),
                        course.getValue().entrySet().stream()
                                .map(topic -> topicScore(topicNames.get(topic.getKey()), topic.getValue()))
                                .toList()))
                .sorted(Comparator.comparing(TopicScoresResponse.CourseScores::courseName))
                .toList();
        return new TopicScoresResponse(weakTopicPercent, result);
    }

    private List<StudentQuizSummary> summaries(String studentId) {
        Instant now = Instant.now();
        Map<String, String> courseNames = courses.findAll().stream()
                .collect(Collectors.toMap(c -> c.id, c -> c.name));
        Map<Long, Attempt> mine = attempts.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(a -> a.quizId, Function.identity()));

        List<StudentQuizSummary> rows = new ArrayList<>();
        for (Quiz quiz : quizzes.findByStatusOrderByDeadlineAsc(QuizStatus.PUBLISHED)) {
            Attempt attempt = mine.get(quiz.id);
            State state;
            if (attempt == null) {
                state = now.isBefore(quiz.deadline) ? State.NOT_STARTED : State.CLOSED;
            } else {
                state = attempt.status == AttemptStatus.SUBMITTED ? State.SUBMITTED : State.IN_PROGRESS;
            }
            rows.add(new StudentQuizSummary(quiz.id, quiz.title,
                    courseNames.getOrDefault(quiz.courseId, quiz.courseId), quiz.questions.size(), quiz.totalMarks(),
                    quiz.timeLimitMinutes, quiz.deadline, state, attempt == null ? null : attempt.earnedMarks));
        }
        return rows;
    }

    /** Starting again returns the same attempt, so there is only ever one. */
    public AttemptResponse start(Long quizId) {
        String studentId = requireStudent();
        try {
            return transaction.execute(status -> {
                Quiz quiz = findPublished(quizId);
                Instant now = Instant.now();
                Attempt attempt = attempts.findForUpdate(quizId, studentId).orElse(null);
                if (attempt == null) {
                    if (!now.isBefore(quiz.deadline)) {
                        throw new AssessmentException(HttpStatus.CONFLICT, "The deadline for this quiz has passed.");
                    }
                    Instant limit = now.plus(Duration.ofMinutes(quiz.timeLimitMinutes));
                    Instant expiresAt = limit.isBefore(quiz.deadline) ? limit : quiz.deadline;
                    attempt = attempts.saveAndFlush(new Attempt(quizId, studentId, now, expiresAt));
                }
                finishIfOverdue(attempt, quiz, now);
                return view(quiz, attempt, now);
            });
        } catch (DataIntegrityViolationException e) {
            // Another request started the same attempt at the same moment. Return that one.
            // PostgreSQL cannot continue the failed transaction, so everything below uses new ones.
            if (attempts.findByQuizIdAndStudentId(quizId, studentId).isEmpty()) {
                throw e;
            }
            return get(quizId, studentId);
        }
    }

    public AttemptResponse get(Long quizId) {
        return get(quizId, requireStudent());
    }

    private AttemptResponse get(Long quizId, String studentId) {
        return transaction.execute(status -> {
            Quiz quiz = findPublished(quizId);
            Attempt attempt = lock(quizId, studentId);
            Instant now = Instant.now();
            finishIfOverdue(attempt, quiz, now);
            return view(quiz, attempt, now);
        });
    }

    @Transactional
    public void saveAnswer(Long quizId, Long questionId, AnswerRequest request) {
        String studentId = requireStudent();
        Quiz quiz = findPublished(quizId);
        Attempt attempt = lock(quizId, studentId);
        if (attempt.status == AttemptStatus.SUBMITTED) {
            throw new AssessmentException(HttpStatus.CONFLICT, "You already submitted this quiz.");
        }
        if (isOverdue(attempt, Instant.now())) {
            throw new AssessmentException(HttpStatus.CONFLICT, "Time is up, so this answer was not saved.");
        }
        if (quiz.questions.stream().noneMatch(q -> q.id.equals(questionId))) {
            throw new AssessmentException(HttpStatus.NOT_FOUND, "Question not found.");
        }
        Integer selected = request.selectedOption();
        if (selected != null && (selected < 0 || selected >= QuizService.OPTION_COUNT)) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "Unknown answer.");
        }

        AttemptAnswer answer = attempt.answers.stream()
                .filter(a -> a.questionId.equals(questionId))
                .findFirst()
                .orElseGet(() -> {
                    AttemptAnswer added = new AttemptAnswer(questionId);
                    attempt.answers.add(added);
                    return added;
                });
        answer.selectedOption = selected;
        answer.markedForReview = request.markedForReview();
    }

    /** Submitting again changes nothing and returns the same result. */
    @Transactional
    public ResultResponse submit(Long quizId) {
        String studentId = requireStudent();
        Quiz quiz = findPublished(quizId);
        Attempt attempt = lock(quizId, studentId);
        if (attempt.status == AttemptStatus.IN_PROGRESS) {
            finish(attempt, quiz, Instant.now());
        }
        return result(quiz, attempt);
    }

    // ---- Marking ----

    private static boolean isOverdue(Attempt attempt, Instant now) {
        return attempt.status == AttemptStatus.IN_PROGRESS && now.isAfter(attempt.expiresAt.plus(GRACE));
    }

    private void finishIfOverdue(Attempt attempt, Quiz quiz, Instant now) {
        if (isOverdue(attempt, now)) {
            finish(attempt, quiz, now);
        }
    }

    /** Marks the saved answers and awards XP. Call only with a locked, unfinished attempt. */
    private void finish(Attempt attempt, Quiz quiz, Instant now) {
        Map<Long, Integer> chosen = chosenOptions(attempt);
        int earned = 0;
        int correct = 0;
        for (Question question : quiz.questions) {
            if (isCorrect(question, chosen.get(question.id))) {
                earned += question.marks;
                correct++;
            }
        }
        attempt.status = AttemptStatus.SUBMITTED;
        attempt.submittedAt = now.isBefore(attempt.expiresAt) ? now : attempt.expiresAt;
        attempt.earnedMarks = earned;
        attempt.correctCount = correct;
        attempt.xpAwarded = leaderboard.record(new LeaderboardService.QuizResult(
                "assessment-" + attempt.id, quiz.courseId, attempt.studentId, correct, quiz.questions.size()
        )).xpAwarded();
    }

    private static boolean isCorrect(Question question, Integer selected) {
        return question.correctOption.equals(selected);
    }

    private static <K> void addMarks(Map<K, int[]> byTopic, K topic, Question question, boolean correct) {
        int[] score = byTopic.computeIfAbsent(topic, key -> new int[2]); // {earned, total}
        score[0] += correct ? question.marks : 0;
        score[1] += question.marks;
    }

    /** "Weak" is compared before rounding, so 49.9% is still weak. */
    private ResultResponse.TopicScore topicScore(String name, int[] score) {
        return new ResultResponse.TopicScore(name, score[0], score[1], score[0] * 100 / score[1],
                score[0] * 100 < weakTopicPercent * score[1]);
    }

    private static Map<Long, Integer> chosenOptions(Attempt attempt) {
        Map<Long, Integer> chosen = new HashMap<>();
        for (AttemptAnswer answer : attempt.answers) {
            chosen.put(answer.questionId, answer.selectedOption);
        }
        return chosen;
    }

    private ResultResponse result(Quiz quiz, Attempt attempt) {
        Map<Long, Integer> chosen = chosenOptions(attempt);
        Map<String, int[]> byTopic = new LinkedHashMap<>(); // topic -> {earned, total}
        List<ResultResponse.ReviewItem> review = new ArrayList<>();
        for (Question question : quiz.questions) {
            Integer selected = chosen.get(question.id);
            boolean correct = isCorrect(question, selected);
            addMarks(byTopic, question.topic.name, question, correct);
            review.add(new ResultResponse.ReviewItem(question.id, question.text, question.topic.name, question.marks,
                    List.copyOf(question.options), selected, question.correctOption, correct));
        }
        List<ResultResponse.TopicScore> topicScores = byTopic.entrySet().stream()
                .map(e -> topicScore(e.getKey(), e.getValue()))
                .toList();
        int total = quiz.totalMarks();
        return new ResultResponse(quiz.id, quiz.title, attempt.earnedMarks, total, attempt.earnedMarks * 100 / total,
                attempt.correctCount, quiz.questions.size(), attempt.xpAwarded, weakTopicPercent, topicScores, review);
    }

    private AttemptResponse view(Quiz quiz, Attempt attempt, Instant now) {
        String courseName = courses.findById(quiz.courseId).map((Course c) -> c.name).orElse(quiz.courseId);
        if (attempt.status == AttemptStatus.SUBMITTED) {
            return new AttemptResponse(quiz.id, quiz.title, courseName, attempt.status, 0, List.of(),
                    result(quiz, attempt));
        }
        Map<Long, AttemptAnswer> saved = attempt.answers.stream()
                .collect(Collectors.toMap(a -> a.questionId, Function.identity()));
        List<AttemptResponse.QuestionItem> questions = quiz.questions.stream()
                .map(q -> {
                    AttemptAnswer answer = saved.get(q.id);
                    return new AttemptResponse.QuestionItem(q.id, q.text, q.topic.name, q.marks,
                            List.copyOf(q.options), answer == null ? null : answer.selectedOption,
                            answer != null && answer.markedForReview);
                })
                .toList();
        long remaining = Math.max(0, Duration.between(now, attempt.expiresAt).toSeconds());
        return new AttemptResponse(quiz.id, quiz.title, courseName, attempt.status, remaining, questions, null);
    }

    // ---- Lookups ----

    private String requireStudent() {
        var user = currentUser.get();
        if (user.role() != Role.STUDENT) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "You are not allowed to do this.");
        }
        return user.id();
    }

    private Quiz findPublished(Long quizId) {
        return quizzes.findByIdAndStatus(quizId, QuizStatus.PUBLISHED)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "Quiz not found."));
    }

    private Attempt lock(Long quizId, String studentId) {
        return attempts.findForUpdate(quizId, studentId)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "You have not started this quiz."));
    }
}
