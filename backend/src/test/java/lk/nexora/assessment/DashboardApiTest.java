package lk.nexora.assessment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.nexora.assessment.model.Attempt;
import lk.nexora.assessment.model.AttemptAnswer;
import lk.nexora.assessment.model.AttemptStatus;
import lk.nexora.assessment.repo.AttemptRepo;
import lk.nexora.assessment.repo.TopicRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The topic scores on the student's dashboard. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class DashboardApiTest {

    private static final String QUIZZES = "/api/assessment/student/quizzes";
    private static final String SCORES = "/api/assessment/student/topic-scores";
    private static final String OTHER_STUDENT_ID = "STU001";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    TopicRepo topics;
    @Autowired
    AttemptRepo attempts;

    /** Scores add up over all quizzes, so each test starts with no attempts. */
    @BeforeEach
    void clearAttempts() {
        attempts.deleteAll();
    }

    @Test
    void noSubmittedQuizzesGivesNoScores() throws Exception {
        mvc.perform(get(SCORES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weakTopicPercent").value(50))
                .andExpect(jsonPath("$.courses").isEmpty());
    }

    @Test
    void addsUpMarksAcrossSubmittedQuizzes() throws Exception {
        long first = publishQuiz("python", 10);
        long second = publishQuiz("python", 30);
        answerAndSubmit(first, 1); // right
        answerAndSubmit(second, 0); // wrong

        mvc.perform(get(SCORES))
                .andExpect(jsonPath("$.courses.length()").value(1))
                .andExpect(jsonPath("$.courses[0].courseName").value("Python Programming"))
                .andExpect(jsonPath("$.courses[0].topics.length()").value(1))
                .andExpect(jsonPath("$.courses[0].topics[0].earnedMarks").value(10))
                .andExpect(jsonPath("$.courses[0].topics[0].totalMarks").value(40))
                .andExpect(jsonPath("$.courses[0].topics[0].percent").value(25))
                .andExpect(jsonPath("$.courses[0].topics[0].weak").value(true));
    }

    @Test
    void unfinishedAndUnstartedQuizzesDoNotCount() throws Exception {
        publishQuiz("python", 10);
        long running = publishQuiz("python", 20);
        start(running);

        mvc.perform(get(SCORES)).andExpect(jsonPath("$.courses").isEmpty());
    }

    @Test
    void aTimedOutAttemptIsSubmittedAndCounted() throws Exception {
        long quiz = publishQuiz("python", 10);
        answer(quiz, 1);
        Attempt attempt = attempts.findByStudentId("STU004").get(0);
        attempt.expiresAt = Instant.now().minusSeconds(60).truncatedTo(ChronoUnit.SECONDS);
        attempts.save(attempt);

        mvc.perform(get(SCORES)).andExpect(jsonPath("$.courses[0].topics[0].earnedMarks").value(10));
        assertEquals(AttemptStatus.SUBMITTED, attempts.findById(attempt.id).orElseThrow().status);
    }

    /** "python" and "cpp" both have a topic called "Functions". */
    @Test
    void sameTopicNameInTwoCoursesStaysSeparate() throws Exception {
        answerAndSubmit(publishQuiz("python", "Functions", 10), 1);
        answerAndSubmit(publishQuiz("cpp", "Functions", 10), 0);

        mvc.perform(get(SCORES))
                .andExpect(jsonPath("$.courses.length()").value(2))
                .andExpect(jsonPath("$.courses[0].courseId").value("cpp"))
                .andExpect(jsonPath("$.courses[0].topics[0].percent").value(0))
                .andExpect(jsonPath("$.courses[1].courseId").value("python"))
                .andExpect(jsonPath("$.courses[1].topics[0].percent").value(100));
    }

    @Test
    void exactlyHalfIsNotWeakButJustUnderIs() throws Exception {
        for (int right : new int[]{50, 49}) {
            attempts.deleteAll();
            answerAndSubmit(publishQuiz("python", right), 1);
            answerAndSubmit(publishQuiz("python", 100 - right), 0);

            mvc.perform(get(SCORES))
                    .andExpect(jsonPath("$.courses[0].topics[0].percent").value(right))
                    .andExpect(jsonPath("$.courses[0].topics[0].weak").value(right < 50));
        }
    }

    @Test
    void anotherStudentsWorkIsNeverShown() throws Exception {
        long quiz = publishQuiz("python", 10);
        long question = start(quiz).get("questions").get(0).get("id").asLong();
        attempts.deleteAll(); // keep only the other student's attempt

        Instant now = Instant.now();
        Attempt other = new Attempt(quiz, OTHER_STUDENT_ID, now, now.plusSeconds(600));
        AttemptAnswer answer = new AttemptAnswer(question);
        answer.selectedOption = 1;
        other.answers.add(answer);
        other.status = AttemptStatus.SUBMITTED;
        other.submittedAt = now;
        other.earnedMarks = 10;
        attempts.save(other);

        mvc.perform(get(SCORES)).andExpect(jsonPath("$.courses").isEmpty());
        String list = mvc.perform(get(QUIZZES)).andReturn().getResponse().getContentAsString();
        JsonNode row = null;
        for (JsonNode candidate : json.readTree(list)) {
            if (candidate.get("id").asLong() == quiz) {
                row = candidate;
            }
        }
        assertNotNull(row);
        assertEquals("NOT_STARTED", row.get("state").asText());
        assertTrue(row.get("earnedMarks").isNull());
    }

    @Test
    void onlyStudentsCanReadTopicScores() throws Exception {
        mvc.perform(get(SCORES).header("X-Demo-User", "instructor")).andExpect(status().isForbidden());
    }

    // ---- Helpers ----

    private long publishQuiz(String courseId, int marks) throws Exception {
        return publishQuiz(courseId, topics.findByCourseIdOrderById(courseId).get(0).name, marks);
    }

    /** A published quiz with one question. The correct answer is option 1. */
    private long publishQuiz(String courseId, String topicName, int marks) throws Exception {
        long topic = topics.findByCourseIdOrderById(courseId).stream()
                .filter(t -> t.name.equals(topicName))
                .findFirst().orElseThrow().id;
        String body = json.writeValueAsString(Map.of("title", "Dashboard test", "courseId", courseId,
                "timeLimitMinutes", 10, "deadline", Instant.now().plus(7, ChronoUnit.DAYS).toString(),
                "questions", List.of(Map.of("text", "Question", "topicId", topic, "marks", marks,
                        "options", List.of("a", "b", "c", "d"), "correctOption", 1))));
        String response = mvc.perform(post("/api/assessment/instructor/quizzes")
                        .header("X-Demo-User", "instructor").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(response).get("id").asLong();
        mvc.perform(post("/api/assessment/instructor/quizzes/" + id + "/publish")
                .header("X-Demo-User", "instructor")).andExpect(status().isOk());
        return id;
    }

    private JsonNode start(long quiz) throws Exception {
        return json.readTree(mvc.perform(post(QUIZZES + "/" + quiz + "/attempt"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    private void answer(long quiz, int option) throws Exception {
        long question = start(quiz).get("questions").get(0).get("id").asLong();
        mvc.perform(put(QUIZZES + "/" + quiz + "/attempt/answers/" + question)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectedOption\":" + option + ",\"markedForReview\":false}"))
                .andExpect(status().isNoContent());
    }

    private void answerAndSubmit(long quiz, int option) throws Exception {
        answer(quiz, option);
        mvc.perform(post(QUIZZES + "/" + quiz + "/attempt/submit")).andExpect(status().isOk());
    }
}
