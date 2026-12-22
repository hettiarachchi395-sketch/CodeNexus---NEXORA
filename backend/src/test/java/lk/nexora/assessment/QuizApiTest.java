package lk.nexora.assessment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.nexora.assessment.model.Quiz;
import lk.nexora.assessment.repo.QuizRepo;
import lk.nexora.assessment.repo.TopicRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class QuizApiTest {

    private static final String QUIZZES = "/api/assessment/instructor/quizzes";
    private static final String STUDENT_QUIZZES = "/api/assessment/student/quizzes";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    TopicRepo topics;
    @Autowired
    QuizRepo quizzes;

    // ---- Create and edit ----

    @Test
    void createsEditsAndReopensADraft() throws Exception {
        JsonNode created = create(fullQuiz());

        Map<String, Object> edited = fullQuiz();
        edited.put("version", created.get("version").asLong());
        edited.put("title", "Edited title");
        Map<String, Object> second = question();
        second.put("text", "Second question");
        second.put("marks", 5);
        second.put("correctOption", 3);
        edited.put("questions", List.of(question(), second));
        send(put(path(created)), edited).andExpect(status().isOk());

        asInstructor(get(path(created)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Edited title"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.totalMarks").value(25))
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andExpect(jsonPath("$.questions[0].options[1]").value("4 times"))
                .andExpect(jsonPath("$.questions[1].text").value("Second question"))
                .andExpect(jsonPath("$.questions[1].correctOption").value(3));
    }

    @Test
    void savesAnUnfinishedDraft() throws Exception {
        Map<String, Object> quiz = new HashMap<>(Map.of("title", "Only a title", "courseId", "python",
                "questions", List.of(Map.of("text", "Not finished"))));

        send(post(QUIZZES), quiz)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questions[0].options.length()").value(4));
    }

    @Test
    void ignoresStatusAndInstructorFromTheBrowser() throws Exception {
        Map<String, Object> quiz = fullQuiz();
        quiz.put("status", "PUBLISHED");
        quiz.put("instructorId", 999);

        JsonNode created = create(quiz);

        // Opening it as the demo instructor proves that instructor 999 was ignored.
        asInstructor(get(path(created))).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void rejectsASaveFromAnOldTab() throws Exception {
        JsonNode created = create(fullQuiz());
        Map<String, Object> edit = fullQuiz();
        edit.put("version", created.get("version").asLong());
        send(put(path(created)), edit).andExpect(status().isOk());

        send(put(path(created)), edit).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {"noTitle", "longTitle", "unknownCourse", "zeroMinutes", "topicFromOtherCourse",
            "zeroMarks", "fiveOptions", "unknownCorrectOption"})
    void rejectsInvalidDrafts(String problem) throws Exception {
        Map<String, Object> quiz = fullQuiz();
        Map<String, Object> question = question();
        quiz.put("questions", List.of(question));
        switch (problem) {
            case "noTitle" -> quiz.put("title", "  ");
            case "longTitle" -> quiz.put("title", "x".repeat(201));
            case "unknownCourse" -> quiz.put("courseId", "nope");
            case "zeroMinutes" -> quiz.put("timeLimitMinutes", 0);
            case "topicFromOtherCourse" -> question.put("topicId", topicId("robotics"));
            case "zeroMarks" -> question.put("marks", 0);
            case "fiveOptions" -> question.put("options", List.of("1", "2", "3", "4", "5"));
            case "unknownCorrectOption" -> question.put("correctOption", 4);
            default -> throw new IllegalArgumentException(problem);
        }

        send(post(QUIZZES), quiz).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    void rejectsUnreadableJson() throws Exception {
        asInstructor(post(QUIZZES).contentType(MediaType.APPLICATION_JSON).content("{\"timeLimitMinutes\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    // ---- Publish ----

    @Test
    void publishesOnceAndThenLocksTheQuiz() throws Exception {
        JsonNode created = create(fullQuiz());
        String body = asInstructor(post(path(created) + "/publish"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publishedAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        // Use the newest version, so the 409 comes from the published status.
        Map<String, Object> edit = fullQuiz();
        edit.put("version", json.readTree(body).get("version").asLong());
        send(put(path(created)), edit)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString("already published")));
        asInstructor(post(path(created) + "/publish")).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {"noMinutes", "noDeadline", "pastDeadline", "noQuestions", "noText", "noTopic",
            "noMarks", "emptyOption", "threeOptions", "noCorrectOption"})
    void doesNotPublishAnUnfinishedQuiz(String problem) throws Exception {
        Map<String, Object> quiz = fullQuiz();
        Map<String, Object> question = question();
        quiz.put("questions", List.of(question));
        switch (problem) {
            case "noMinutes" -> quiz.remove("timeLimitMinutes");
            case "noDeadline" -> quiz.remove("deadline");
            case "pastDeadline" -> quiz.put("deadline", Instant.now().minus(1, ChronoUnit.HOURS).toString());
            case "noQuestions" -> quiz.put("questions", List.of());
            case "noText" -> question.put("text", " ");
            case "noTopic" -> question.remove("topicId");
            case "noMarks" -> question.remove("marks");
            case "emptyOption" -> question.put("options", List.of("a", "b", " ", "d"));
            case "threeOptions" -> question.put("options", List.of("a", "b", "c"));
            case "noCorrectOption" -> question.remove("correctOption");
            default -> throw new IllegalArgumentException(problem);
        }
        JsonNode created = create(quiz);

        asInstructor(post(path(created) + "/publish"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
        asInstructor(get(path(created))).andExpect(jsonPath("$.status").value("DRAFT"));
    }

    // ---- Who can see what ----

    @Test
    void studentsCannotUseInstructorApis() throws Exception {
        JsonNode created = create(fullQuiz());
        String body = json.writeValueAsString(fullQuiz());

        mvc.perform(get("/api/assessment/instructor/courses")).andExpect(status().isForbidden());
        mvc.perform(get(QUIZZES)).andExpect(status().isForbidden());
        mvc.perform(get(path(created))).andExpect(status().isForbidden());
        mvc.perform(post(QUIZZES).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(put(path(created)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post(path(created) + "/publish")).andExpect(status().isForbidden());
    }

    @Test
    void instructorsCannotOpenEachOthersQuizzes() throws Exception {
        Quiz other = new Quiz(999L);
        other.title = "Someone else's quiz";
        other.courseId = "python";
        Long id = quizzes.save(other).id;

        asInstructor(get(QUIZZES + "/" + id)).andExpect(status().isNotFound());
        send(put(QUIZZES + "/" + id), fullQuiz()).andExpect(status().isNotFound());
        asInstructor(post(QUIZZES + "/" + id + "/publish")).andExpect(status().isNotFound());
        asInstructor(get(QUIZZES)).andExpect(content().string(not(containsString("Someone else's quiz"))));
    }

    @Test
    void studentsNeverGetTheCorrectAnswer() throws Exception {
        JsonNode created = create(fullQuiz());
        String studentPath = STUDENT_QUIZZES + "/" + created.get("id").asLong();

        mvc.perform(get(studentPath)).andExpect(status().isNotFound());

        asInstructor(post(path(created) + "/publish")).andExpect(status().isOk());
        String body = mvc.perform(get(studentPath))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].options.length()").value(4))
                .andExpect(content().string(not(containsString("correct"))))
                .andReturn().getResponse().getContentAsString();

        // The exact field list. If someone adds a field, they must think about it here.
        Set<String> fields = new TreeSet<>();
        json.readTree(body).get("questions").get(0).fieldNames().forEachRemaining(fields::add);
        org.junit.jupiter.api.Assertions.assertEquals(Set.of("id", "text", "topic", "marks", "options"), fields);
    }

    @Test
    void listsCoursesWithTheirTopics() throws Exception {
        asInstructor(get("/api/assessment/instructor/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[?(@.id=='python')].topics[0].name").value("Loop basics"));
    }

    // ---- Helpers ----

    private Map<String, Object> fullQuiz() {
        Map<String, Object> quiz = new HashMap<>();
        quiz.put("title", "Python loops quiz");
        quiz.put("courseId", "python");
        quiz.put("timeLimitMinutes", 10);
        quiz.put("deadline", Instant.now().plus(7, ChronoUnit.DAYS).toString());
        quiz.put("questions", List.of(question()));
        return quiz;
    }

    private Map<String, Object> question() {
        Map<String, Object> question = new HashMap<>();
        question.put("text", "How many times does \"for i in range(4)\" repeat?");
        question.put("topicId", topicId("python"));
        question.put("marks", 20);
        question.put("options", List.of("3 times", "4 times", "5 times", "It never stops"));
        question.put("correctOption", 1);
        return question;
    }

    private Long topicId(String courseId) {
        return topics.findByCourseIdOrderById(courseId).get(0).id;
    }

    private JsonNode create(Map<String, Object> quiz) throws Exception {
        return json.readTree(send(post(QUIZZES), quiz)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private String path(JsonNode quiz) {
        return QUIZZES + "/" + quiz.get("id").asLong();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return asInstructor(request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private ResultActions asInstructor(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("X-Demo-User", "instructor"));
    }
}
