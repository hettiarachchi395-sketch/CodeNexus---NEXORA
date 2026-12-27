package lk.nexora.assessment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.nexora.assessment.model.Assignment;
import lk.nexora.assessment.repo.AssignmentRepo;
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
class AssignmentApiTest {

    private static final String ASSIGNMENTS = "/api/assessment/instructor/assignments";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    AssignmentRepo assignments;

    // ---- Create and edit ----

    @Test
    void createsEditsAndReopensADraft() throws Exception {
        JsonNode created = create(fullAssignment());

        Map<String, Object> edited = fullAssignment();
        edited.put("version", created.get("version").asLong());
        edited.put("title", "Edited title");
        edited.put("parts", List.of(part("Programming", 35), part("Wiring", 25), part("Evidence", 20)));
        send(put(path(created)), edited).andExpect(status().isOk());

        asInstructor(get(path(created)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Edited title"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.codeLanguage").value("CPP"))
                .andExpect(jsonPath("$.totalMarks").value(80))
                .andExpect(jsonPath("$.parts.length()").value(3))
                .andExpect(jsonPath("$.parts[0].name").value("Programming"))
                .andExpect(jsonPath("$.parts[2].name").value("Evidence"));

        asInstructor(get(ASSIGNMENTS))
                .andExpect(jsonPath("$[?(@.id==" + created.get("id") + ")].courseName").value("Robotics & Arduino"))
                .andExpect(jsonPath("$[?(@.id==" + created.get("id") + ")].totalMarks").value(80));
    }

    @Test
    void savesAnUnfinishedDraft() throws Exception {
        send(post(ASSIGNMENTS), Map.of("title", "Only a title", "courseId", "python"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parts.length()").value(0))
                .andExpect(jsonPath("$.totalMarks").value(0))
                .andExpect(jsonPath("$.needsCode").value(false));
    }

    @Test
    void theServerDecidesStatusOwnerAndTotalMarks() throws Exception {
        Map<String, Object> assignment = fullAssignment();
        assignment.put("status", "PUBLISHED");
        assignment.put("instructorId", "INS999");
        assignment.put("totalMarks", 5000);

        JsonNode created = create(assignment);

        asInstructor(get(path(created)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.totalMarks").value(60));
    }

    @Test
    void dropsTheLanguageWhenNoCodeIsAsked() throws Exception {
        Map<String, Object> assignment = fullAssignment();
        assignment.put("needsCode", false);

        send(post(ASSIGNMENTS), assignment)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codeLanguage").isEmpty());
    }

    @Test
    void rejectsASaveFromAnOldTab() throws Exception {
        JsonNode created = create(fullAssignment());
        Map<String, Object> edit = fullAssignment();
        edit.put("version", created.get("version").asLong());
        edit.put("title", "First tab");
        send(put(path(created)), edit).andExpect(status().isOk());

        send(put(path(created)), edit).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {"noTitle", "longTitle", "unknownCourse", "longInstructions", "zeroMarks",
            "tooManyMarks", "longName", "longDescription", "tooManyParts", "unknownLanguage"})
    void rejectsInvalidDrafts(String problem) throws Exception {
        Map<String, Object> assignment = fullAssignment();
        Map<String, Object> part = part("Wiring", 25);
        assignment.put("parts", List.of(part));
        switch (problem) {
            case "noTitle" -> assignment.put("title", "  ");
            case "longTitle" -> assignment.put("title", "x".repeat(201));
            case "unknownCourse" -> assignment.put("courseId", "nope");
            case "longInstructions" -> assignment.put("instructions", "x".repeat(5001));
            case "zeroMarks" -> part.put("marks", 0);
            case "tooManyMarks" -> part.put("marks", 1001);
            case "longName" -> part.put("name", "x".repeat(201));
            case "longDescription" -> part.put("description", "x".repeat(1001));
            case "tooManyParts" -> assignment.put("parts", Collections.nCopies(21, part));
            case "unknownLanguage" -> assignment.put("codeLanguage", "JAVA");
            default -> throw new IllegalArgumentException(problem);
        }

        send(post(ASSIGNMENTS), assignment)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    // ---- Publish ----

    @Test
    void publishesOnceAndThenLocksTheAssignment() throws Exception {
        JsonNode created = create(fullAssignment());
        String body = asInstructor(post(path(created) + "/publish"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publishedAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        // Use the newest version, so the 409 comes from the published status.
        Map<String, Object> edit = fullAssignment();
        edit.put("version", json.readTree(body).get("version").asLong());
        send(put(path(created)), edit)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString("already published")));
        asInstructor(post(path(created) + "/publish")).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {"noInstructions", "noDeadline", "pastDeadline", "noParts", "noName",
            "noDescription", "noMarks", "nothingToHandIn", "noLanguage"})
    void doesNotPublishAnUnfinishedAssignment(String problem) throws Exception {
        Map<String, Object> assignment = fullAssignment();
        Map<String, Object> part = part("Wiring", 25);
        assignment.put("parts", List.of(part));
        switch (problem) {
            case "noInstructions" -> assignment.put("instructions", " ");
            case "noDeadline" -> assignment.remove("deadline");
            case "pastDeadline" -> assignment.put("deadline", Instant.now().minus(1, ChronoUnit.HOURS).toString());
            case "noParts" -> assignment.put("parts", List.of());
            case "noName" -> part.put("name", " ");
            case "noDescription" -> part.remove("description");
            case "noMarks" -> part.remove("marks");
            case "nothingToHandIn" -> {
                assignment.put("needsCode", false);
                assignment.put("needsExplanation", false);
                assignment.put("needsMedia", false);
            }
            case "noLanguage" -> assignment.remove("codeLanguage");
            default -> throw new IllegalArgumentException(problem);
        }
        JsonNode created = create(assignment);

        asInstructor(post(path(created) + "/publish"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
        asInstructor(get(path(created))).andExpect(jsonPath("$.status").value("DRAFT"));
    }

    // ---- Who can see what ----

    @Test
    void studentsCannotUseInstructorApis() throws Exception {
        JsonNode created = create(fullAssignment());
        String body = json.writeValueAsString(fullAssignment());

        mvc.perform(get(ASSIGNMENTS)).andExpect(status().isForbidden());
        mvc.perform(get(path(created))).andExpect(status().isForbidden());
        mvc.perform(post(ASSIGNMENTS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(put(path(created)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post(path(created) + "/publish")).andExpect(status().isForbidden());
    }

    @Test
    void instructorsCannotOpenEachOthersAssignments() throws Exception {
        Assignment other = new Assignment("INS999");
        other.title = "Someone else's assignment";
        other.courseId = "python";
        Long id = assignments.save(other).id;

        asInstructor(get(ASSIGNMENTS + "/" + id)).andExpect(status().isNotFound());
        send(put(ASSIGNMENTS + "/" + id), fullAssignment()).andExpect(status().isNotFound());
        asInstructor(post(ASSIGNMENTS + "/" + id + "/publish")).andExpect(status().isNotFound());
        asInstructor(get(ASSIGNMENTS)).andExpect(content().string(not(containsString("Someone else's assignment"))));
    }

    // ---- Helpers ----

    private Map<String, Object> fullAssignment() {
        Map<String, Object> assignment = new HashMap<>();
        assignment.put("title", "Arduino LED blink challenge");
        assignment.put("courseId", "robotics");
        assignment.put("instructions", "Build a blinking LED circuit with an Arduino UNO.");
        assignment.put("deadline", Instant.now().plus(7, ChronoUnit.DAYS).toString());
        assignment.put("needsCode", true);
        assignment.put("codeLanguage", "CPP");
        assignment.put("needsExplanation", true);
        assignment.put("needsMedia", true);
        assignment.put("parts", List.of(part("Wiring", 25), part("Programming", 35)));
        return assignment;
    }

    private Map<String, Object> part(String name, int marks) {
        Map<String, Object> part = new HashMap<>();
        part.put("name", name);
        part.put("description", "What we look for in " + name);
        part.put("marks", marks);
        return part;
    }

    private JsonNode create(Map<String, Object> assignment) throws Exception {
        return json.readTree(send(post(ASSIGNMENTS), assignment)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private String path(JsonNode assignment) {
        return ASSIGNMENTS + "/" + assignment.get("id").asLong();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return asInstructor(request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private ResultActions asInstructor(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("X-Demo-User", "instructor"));
    }
}
