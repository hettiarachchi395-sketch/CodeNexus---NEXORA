package lk.nexora.assessment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.nexora.assessment.model.Attempt;
import lk.nexora.assessment.repo.AttemptRepo;
import lk.nexora.assessment.repo.QuizRepo;
import lk.nexora.assessment.repo.TopicRepo;
import lk.nexora.repo.XpAwardRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** A student taking a quiz. Every test publishes its own quiz, so tests do not affect each other. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class AttemptApiTest {

    private static final String STUDENT = "/api/assessment/student/quizzes";
    private static final String STUDENT_ID = "STU004";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    TopicRepo topics;
    @Autowired
    QuizRepo quizzes;
    @Autowired
    AttemptRepo attempts;
    @Autowired
    XpAwardRepo awards;
    @Autowired
    TransactionTemplate transaction;

    // ---- List and start ----

    @Test
    void draftsAreHiddenAndCannotBeStarted() throws Exception {
        long draft = createQuiz(10, 10, 10);

        mvc.perform(get(STUDENT)).andExpect(jsonPath("$[?(@.id==" + draft + ")]").isEmpty());
        mvc.perform(post(attemptPath(draft))).andExpect(status().isNotFound());
    }

    @Test
    void startingSendsQuestionsWithoutCorrectAnswers() throws Exception {
        long quiz = publishQuiz(10, 10);
        mvc.perform(get(STUDENT))
                .andExpect(jsonPath("$[?(@.id==" + quiz + ")].state").value("NOT_STARTED"));

        String body = mvc.perform(post(attemptPath(quiz)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.remainingSeconds").value(allOf(greaterThan(590), lessThanOrEqualTo(600))))
                .andExpect(jsonPath("$.result").value(nullValue()))
                .andExpect(content().string(not(containsString("correct"))))
                .andReturn().getResponse().getContentAsString();

        // The exact field list. If someone adds a field, they must think about it here.
        Set<String> fields = new TreeSet<>();
        json.readTree(body).get("questions").get(0).fieldNames().forEachRemaining(fields::add);
        assertEquals(Set.of("id", "text", "topic", "marks", "options", "selectedOption", "markedForReview"), fields);

        mvc.perform(get(STUDENT))
                .andExpect(jsonPath("$[?(@.id==" + quiz + ")].state").value("IN_PROGRESS"))
                .andExpect(content().string(not(containsString("correct"))));
    }

    @Test
    void startingTwiceKeepsOneAttempt() throws Exception {
        long quiz = publishQuiz(10);
        start(quiz);
        Attempt first = attempt(quiz);

        start(quiz);

        assertEquals(first.id, attempt(quiz).id);
        assertEquals(first.expiresAt, attempt(quiz).expiresAt);
    }

    /**
     * Another request has inserted the attempt but not committed yet. Ours sees nothing, tries to insert,
     * waits, and then hits the unique constraint. It must still answer with the first attempt.
     */
    @Test
    void twoStartsAtOnceReturnTheSameAttempt() throws Exception {
        long quiz = publishQuiz(10);
        ExecutorService other = Executors.newSingleThreadExecutor();
        try {
            Future<JsonNode> second = transaction.execute(status -> {
                Instant now = Instant.now();
                attempts.saveAndFlush(new Attempt(quiz, STUDENT_ID, now, now.plusSeconds(100)));
                Future<JsonNode> request = other.submit(() -> start(quiz));
                sleep(1000);
                assertFalse(request.isDone(), "The second start should be waiting for the first");
                return request;
            });

            JsonNode response = second.get(10, TimeUnit.SECONDS);
            assertEquals("IN_PROGRESS", response.get("status").asText());
            // 100 seconds, not the quiz's 600: this is the first attempt.
            assertTrue(response.get("remainingSeconds").asLong() <= 100);
        } finally {
            other.shutdownNow();
        }
    }

    @Test
    void cannotStartAfterTheDeadline() throws Exception {
        long quiz = publishQuiz(10);
        passDeadline(quiz);

        mvc.perform(post(attemptPath(quiz))).andExpect(status().isConflict());
        mvc.perform(get(STUDENT)).andExpect(jsonPath("$[?(@.id==" + quiz + ")].state").value("CLOSED"));
    }

    @Test
    void theDeadlineCutsTheTimeLimitShort() throws Exception {
        long quiz = createQuiz(60, Instant.now().plus(2, ChronoUnit.MINUTES), 10);
        publish(quiz);

        assertTrue(start(quiz).get("remainingSeconds").asLong() <= 120);
    }

    // ---- Save and resume ----

    @Test
    void savedAnswersComeBackAfterARefresh() throws Exception {
        long quiz = publishQuiz(10, 10);
        List<Long> questions = questionIds(start(quiz));

        save(quiz, questions.get(0), 2, false).andExpect(status().isNoContent());
        save(quiz, questions.get(0), 1, false).andExpect(status().isNoContent());
        save(quiz, questions.get(1), null, true).andExpect(status().isNoContent());

        mvc.perform(get(attemptPath(quiz)))
                .andExpect(jsonPath("$.questions[0].selectedOption").value(1))
                .andExpect(jsonPath("$.questions[1].selectedOption").value(nullValue()))
                .andExpect(jsonPath("$.questions[1].markedForReview").value(true));
    }

    @Test
    void rejectsBadSaves() throws Exception {
        long quiz = publishQuiz(10);
        long otherQuiz = publishQuiz(10);
        save(quiz, 1L, 0, false).andExpect(status().isNotFound()); // not started
        long question = questionIds(start(quiz)).get(0);
        long otherQuestion = questionIds(start(otherQuiz)).get(0);

        save(quiz, question, 4, false).andExpect(status().isBadRequest());
        save(quiz, question, -1, false).andExpect(status().isBadRequest());
        save(quiz, otherQuestion, 0, false).andExpect(status().isNotFound());
    }

    @Test
    void rejectsSavesAfterTimeIsUpAndMarksOnlyEarlierAnswers() throws Exception {
        long quiz = publishQuiz(10, 10);
        List<Long> questions = questionIds(start(quiz));
        save(quiz, questions.get(0), 1, false);
        expire(quiz);

        save(quiz, questions.get(1), 1, false)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString("Time is up")));
        mvc.perform(post(attemptPath(quiz) + "/submit"))
                .andExpect(jsonPath("$.earnedMarks").value(10))
                .andExpect(jsonPath("$.correctCount").value(1));
    }

    @Test
    void anExpiredAttemptIsSubmittedWhenOpened() throws Exception {
        long quiz = publishQuiz(10);
        save(quiz, questionIds(start(quiz)).get(0), 1, false);
        expire(quiz);

        mvc.perform(get(attemptPath(quiz)))
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.questions").isEmpty())
                .andExpect(jsonPath("$.result.earnedMarks").value(10))
                .andExpect(jsonPath("$.result.xpAwarded").value(10));
        assertEquals(attempt(quiz).expiresAt, attempt(quiz).submittedAt);
    }

    @Test
    void anExpiredAttemptIsSubmittedByTheList() throws Exception {
        long quiz = publishQuiz(10);
        save(quiz, questionIds(start(quiz)).get(0), 1, false);
        expire(quiz);

        mvc.perform(get(STUDENT))
                .andExpect(jsonPath("$[?(@.id==" + quiz + ")].state").value("SUBMITTED"))
                .andExpect(jsonPath("$[?(@.id==" + quiz + ")].earnedMarks").value(10));
        assertTrue(awards.existsByAttemptId("assessment-" + attempt(quiz).id));
    }

    /**
     * We hold the attempt row, so both list requests see an expired, unfinished attempt and then wait for it.
     * Only the first may mark it. The second must see it is done and keep the XP.
     */
    @Test
    void twoListRequestsAtOnceMarkAnExpiredAttemptOnce() throws Exception {
        long quiz = publishQuiz(10);
        save(quiz, questionIds(start(quiz)).get(0), 1, false);
        expire(quiz);
        long awardsBefore = awards.count();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<String>> lists = transaction.execute(status -> {
                attempts.findForUpdate(quiz, STUDENT_ID).orElseThrow();
                List<Future<String>> requests = List.of(pool.submit(this::list), pool.submit(this::list));
                sleep(1000);
                requests.forEach(r -> assertFalse(r.isDone(), "Both lists should be waiting for the attempt"));
                return requests;
            });

            for (Future<String> response : lists) {
                JsonNode rows = json.readTree(response.get(10, TimeUnit.SECONDS));
                JsonNode row = null;
                for (JsonNode candidate : rows) {
                    if (candidate.get("id").asLong() == quiz) {
                        row = candidate;
                    }
                }
                assertNotNull(row);
                assertEquals("SUBMITTED", row.get("state").asText());
                assertEquals(10, row.get("earnedMarks").asInt());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(awardsBefore + 1, awards.count());
        assertEquals(10, attempt(quiz).xpAwarded);
    }

    // ---- Submit and results ----

    @Test
    void marksTheQuizWithTopicScoresAndReview() throws Exception {
        // Questions 1 and 2 are in the first topic, question 3 in the second.
        long quiz = publishQuiz(10, 30, 5);
        List<Long> questions = questionIds(start(quiz));
        save(quiz, questions.get(0), 1, false); // right
        save(quiz, questions.get(1), 0, false); // wrong
        // question 3 not answered

        mvc.perform(post(attemptPath(quiz) + "/submit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.earnedMarks").value(10))
                .andExpect(jsonPath("$.totalMarks").value(45))
                .andExpect(jsonPath("$.percent").value(22))
                .andExpect(jsonPath("$.correctCount").value(1))
                .andExpect(jsonPath("$.questionCount").value(3))
                .andExpect(jsonPath("$.xpAwarded").value(10))
                .andExpect(jsonPath("$.weakTopicPercent").value(50))
                .andExpect(jsonPath("$.topics[0].percent").value(25))
                .andExpect(jsonPath("$.topics[0].weak").value(true))
                .andExpect(jsonPath("$.topics[1].percent").value(0))
                .andExpect(jsonPath("$.review[0].correct").value(true))
                .andExpect(jsonPath("$.review[1].selectedOption").value(0))
                .andExpect(jsonPath("$.review[1].correctOption").value(1))
                .andExpect(jsonPath("$.review[2].selectedOption").value(nullValue()))
                .andExpect(jsonPath("$.review[2].correct").value(false));
    }

    @Test
    void exactlyHalfIsNotWeakButJustUnderIs() throws Exception {
        // First topic: 50 of 100 marks. Then the same with 49 of 100.
        for (int right : new int[]{50, 49}) {
            long quiz = publishQuiz(right, 100 - right);
            save(quiz, questionIds(start(quiz)).get(0), 1, false);

            mvc.perform(post(attemptPath(quiz) + "/submit"))
                    .andExpect(jsonPath("$.topics[0].percent").value(right))
                    .andExpect(jsonPath("$.topics[0].weak").value(right < 50));
        }
    }

    @Test
    void submittingTwiceChangesNothing() throws Exception {
        long quiz = publishQuiz(10);
        long question = questionIds(start(quiz)).get(0);
        save(quiz, question, 1, false);
        long awardsBefore = awards.count();

        String first = submit(quiz);
        Instant submittedAt = attempt(quiz).submittedAt;
        save(quiz, question, 0, false).andExpect(status().isConflict());

        assertEquals(first, submit(quiz));
        assertEquals(submittedAt, attempt(quiz).submittedAt);
        assertEquals(awardsBefore + 1, awards.count());
        start(quiz); // no second attempt either
        mvc.perform(get(attemptPath(quiz))).andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void twoSubmitsAtOnceAwardXpOnce() throws Exception {
        long quiz = publishQuiz(10);
        save(quiz, questionIds(start(quiz)).get(0), 1, false);
        long awardsBefore = awards.count();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<String>> results = pool.invokeAll(List.of(() -> submit(quiz), () -> submit(quiz)));
            assertEquals(results.get(0).get(), results.get(1).get());
        } finally {
            pool.shutdownNow();
        }
        assertEquals(awardsBefore + 1, awards.count());
        assertEquals(10, attempt(quiz).xpAwarded);
    }

    @Test
    void onlyStudentsCanUseTheStudentApis() throws Exception {
        long quiz = publishQuiz(10);

        mvc.perform(get(STUDENT).header("X-Demo-User", "instructor")).andExpect(status().isForbidden());
        mvc.perform(post(attemptPath(quiz)).header("X-Demo-User", "instructor")).andExpect(status().isForbidden());
        mvc.perform(post(attemptPath(quiz) + "/submit")).andExpect(status().isNotFound()); // not started
        mvc.perform(get(attemptPath(quiz))).andExpect(status().isNotFound());
    }

    // ---- Helpers ----

    /** Publishes a 10-minute quiz. The last question is in a second topic when there are 3 or more. */
    private long publishQuiz(int... marks) throws Exception {
        long id = createQuiz(10, marks);
        publish(id);
        return id;
    }

    private long createQuiz(int minutes, int... marks) throws Exception {
        return createQuiz(minutes, Instant.now().plus(7, ChronoUnit.DAYS), marks);
    }

    private long createQuiz(int minutes, Instant deadline, int... marks) throws Exception {
        var courseTopics = topics.findByCourseIdOrderById("python");
        List<Map<String, Object>> questions = new ArrayList<>();
        for (int i = 0; i < marks.length; i++) {
            boolean secondTopic = marks.length >= 3 && i == marks.length - 1;
            questions.add(Map.of("text", "Question " + (i + 1), "topicId", courseTopics.get(secondTopic ? 1 : 0).id,
                    "marks", marks[i], "options", List.of("a", "b", "c", "d"), "correctOption", 1));
        }
        String body = json.writeValueAsString(Map.of("title", "Attempt test", "courseId", "python",
                "timeLimitMinutes", minutes, "deadline", deadline.toString(), "questions", questions));
        String response = mvc.perform(post("/api/assessment/instructor/quizzes")
                        .header("X-Demo-User", "instructor").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }

    private void publish(long quiz) throws Exception {
        mvc.perform(post("/api/assessment/instructor/quizzes/" + quiz + "/publish")
                .header("X-Demo-User", "instructor")).andExpect(status().isOk());
    }

    private static String attemptPath(long quiz) {
        return STUDENT + "/" + quiz + "/attempt";
    }

    private JsonNode start(long quiz) throws Exception {
        return json.readTree(mvc.perform(post(attemptPath(quiz)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    private static List<Long> questionIds(JsonNode attempt) {
        List<Long> ids = new ArrayList<>();
        attempt.get("questions").forEach(q -> ids.add(q.get("id").asLong()));
        return ids;
    }

    private ResultActions save(long quiz, long question, Integer option, boolean review) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("selectedOption", option);
        body.put("markedForReview", review);
        return mvc.perform(put(attemptPath(quiz) + "/answers/" + question)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private String list() throws Exception {
        return mvc.perform(get(STUDENT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private String submit(long quiz) throws Exception {
        return mvc.perform(post(attemptPath(quiz) + "/submit"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private Attempt attempt(long quiz) {
        return attempts.findByQuizIdAndStudentId(quiz, STUDENT_ID).orElseThrow();
    }

    /** Moves the end of the attempt into the past, instead of waiting. */
    private void expire(long quiz) {
        Attempt attempt = attempt(quiz);
        // Whole seconds, so the database returns exactly the same value.
        attempt.expiresAt = Instant.now().minusSeconds(60).truncatedTo(ChronoUnit.SECONDS);
        attempts.save(attempt);
    }

    private void passDeadline(long quiz) {
        transaction.executeWithoutResult(status ->
                quizzes.findById(quiz).orElseThrow().deadline = Instant.now().minusSeconds(60));
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
