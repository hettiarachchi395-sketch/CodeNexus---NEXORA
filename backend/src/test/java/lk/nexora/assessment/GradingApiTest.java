package lk.nexora.assessment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.nexora.assessment.model.*;
import lk.nexora.assessment.repo.AssignmentRepo;
import lk.nexora.assessment.repo.GradeRepo;
import lk.nexora.assessment.repo.SubmissionRepo;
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
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Grading assignments. Runs on H2 by default, and also on a real PostgreSQL when
 * SPRING_DATASOURCE_URL points to an empty test database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class GradingApiTest {

    private static final String MINE = "/api/assessment/student/assignments";
    private static final String INSTRUCTOR = "/api/assessment/instructor/assignments";
    private static final String EXPLANATION = "HIGH turns the LED on and LOW turns it off.";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    AssignmentRepo assignments;
    @Autowired
    SubmissionRepo submissions;
    @Autowired
    GradeRepo grades;

    /** A published assignment with two parts (25 and 35 marks), submitted by the demo student. */
    private record Work(long assignment, long submission, long wiring, long code) {
        String path() {
            return INSTRUCTOR + "/" + assignment + "/submissions/" + submission;
        }
    }

    // ---- Draft, publish, update ----

    @Test
    void aDraftIsHiddenAndPublishingShowsItWithTheServersTotal() throws Exception {
        Work work = submittedWork();
        asInstructor(get(INSTRUCTOR + "/" + work.assignment + "/submissions"))
                .andExpect(jsonPath("$[0].gradeState").value("WAITING"))
                .andExpect(jsonPath("$[0].total").isEmpty());

        // A draft may leave a part without a mark.
        grade(work, null, false, "Good start", Map.of(work.wiring, 20))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("DRAFT"))
                .andExpect(jsonPath("$.total").value(20));
        asStudent(get(MINE + "/" + work.assignment))
                .andExpect(jsonPath("$.work.grade").isEmpty())
                .andExpect(jsonPath("$.work.regrading").value(false));
        assertSummary(work, "SUBMITTED", null);

        grade(work, 0L, true, "Well done\r\nTidy wires", Map.of(work.wiring, 25, work.code, 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("PUBLISHED"))
                .andExpect(jsonPath("$.total").value(25));

        asStudent(get(MINE + "/" + work.assignment))
                .andExpect(jsonPath("$.work.grade.total").value(25))
                .andExpect(jsonPath("$.work.grade.feedback").value("Well done\nTidy wires"))
                .andExpect(jsonPath("$.work.grade.parts[0].name").value("Wiring"))
                .andExpect(jsonPath("$.work.grade.parts[0].earned").value(25))
                .andExpect(jsonPath("$.work.grade.parts[1].earned").value(0))
                .andExpect(jsonPath("$.work.grade.parts[1].marks").value(35));
        assertSummary(work, "GRADED", 25);
        asInstructor(get(INSTRUCTOR + "/" + work.assignment + "/submissions"))
                .andExpect(jsonPath("$[0].gradeState").value("PUBLISHED"))
                .andExpect(jsonPath("$[0].total").value(25));
    }

    @Test
    void aPublishedGradeCanBeUpdatedButNotTurnedBackIntoADraft() throws Exception {
        Work work = submittedWork();
        grade(work, null, true, "", full(work)).andExpect(jsonPath("$.total").value(60));

        grade(work, 0L, false, "", Map.of()).andExpect(status().isConflict());

        // Only one mark changes. The version still moves.
        grade(work, 0L, true, "", Map.of(work.wiring, 10, work.code, 35))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.total").value(45));
        asStudent(get(MINE + "/" + work.assignment)).andExpect(jsonPath("$.work.grade.total").value(45));
        asInstructor(get(work.path()))
                .andExpect(jsonPath("$.grade.version").value(1))
                .andExpect(jsonPath("$.grade.marks['" + work.wiring + "']").value(10));
    }

    // ---- Checks ----

    @ParameterizedTest
    @ValueSource(strings = {"-1", "26", "2.5", "\"ten\"", "99999999999"})
    void refusesAWrongMark(String mark) throws Exception {
        Work work = submittedWork();
        asInstructor(put(work.path() + "/grade").contentType(MediaType.APPLICATION_JSON)
                .content("{\"workSubmittedAt\":\"" + submittedAt(work) + "\",\"publish\":false,"
                        + "\"marks\":{\"" + work.wiring + "\":" + mark + "}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
        assertTrue(grades.findBySubmissionId(work.submission).isEmpty());
    }

    @Test
    void publishingNeedsEveryMarkAndOnlyKnownParts() throws Exception {
        Work work = submittedWork();
        Work other = submittedWork();

        grade(work, null, true, "", Map.of(work.wiring, 20)).andExpect(status().isBadRequest());
        grade(work, null, false, "", Map.of(other.wiring, 1)).andExpect(status().isBadRequest());
        grade(work, null, false, "x".repeat(5001), Map.of()).andExpect(status().isBadRequest());

        assertTrue(grades.findBySubmissionId(work.submission).isEmpty());
    }

    // ---- Replaced work and old tabs ----

    @Test
    void replacingGradedWorkHidesTheGradeUntilItIsGradedAgain() throws Exception {
        Work work = submittedWork();
        String seen = submittedAt(work);
        grade(work, null, true, "Nice", full(work)).andExpect(status().isOk());

        submit(work.assignment, "new code");

        asStudent(get(MINE + "/" + work.assignment))
                .andExpect(jsonPath("$.work.grade").isEmpty())
                .andExpect(jsonPath("$.work.regrading").value(true));
        assertSummary(work, "SUBMITTED", null);
        asInstructor(get(work.path()))
                .andExpect(jsonPath("$.grade.state").value("WORK_CHANGED"))
                .andExpect(jsonPath("$.grade.total").value(60));
        asInstructor(get(INSTRUCTOR + "/" + work.assignment + "/submissions"))
                .andExpect(jsonPath("$[0].gradeState").value("WORK_CHANGED"))
                .andExpect(jsonPath("$[0].total").isEmpty());

        // The instructor still has the old work on screen.
        gradeAs(work, seen, 0L, true, "Nice", full(work)).andExpect(status().isConflict());

        // After opening the new work, a draft is allowed again and stays hidden.
        grade(work, 0L, false, "Look again", Map.of()).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("DRAFT"));
        asStudent(get(MINE + "/" + work.assignment))
                .andExpect(jsonPath("$.work.grade").isEmpty())
                .andExpect(jsonPath("$.work.regrading").value(false));

        grade(work, 1L, true, "Better", full(work)).andExpect(status().isOk());
        asStudent(get(MINE + "/" + work.assignment)).andExpect(jsonPath("$.work.grade.feedback").value("Better"));
    }

    @Test
    void anOldTabCannotOverwriteANewerGrade() throws Exception {
        Work work = submittedWork();
        grade(work, null, false, "first", Map.of()).andExpect(status().isOk());

        grade(work, null, false, "second tab", Map.of()).andExpect(status().isConflict());
        grade(work, 7L, false, "wrong version", Map.of()).andExpect(status().isConflict());
        gradeAs(work, null, 0L, false, "no work time", Map.of()).andExpect(status().isConflict());

        assertEquals("first", grades.findBySubmissionId(work.submission).orElseThrow().feedback);
    }

    @Test
    void gradingAndReplacingAtOnceNeverGradesUnseenWork() throws Exception {
        for (int round = 0; round < 10; round++) {
            Work work = submittedWork();
            String seen = submittedAt(work);

            ExecutorService pool = Executors.newFixedThreadPool(2);
            CyclicBarrier together = new CyclicBarrier(2);
            try {
                Future<Integer> graded = pool.submit(() -> {
                    together.await();
                    return gradeAs(work, seen, null, true, "", full(work)).andReturn().getResponse().getStatus();
                });
                Future<?> replaced = pool.submit(() -> {
                    together.await();
                    submit(work.assignment, "replaced");
                    return null;
                });
                int status = graded.get(30, TimeUnit.SECONDS);
                replaced.get(30, TimeUnit.SECONDS);
                assertTrue(status == 200 || status == 409, "status " + status);
            } finally {
                pool.shutdownNow();
            }
            // Whichever came first, the student never sees a grade for the replaced work.
            asStudent(get(MINE + "/" + work.assignment)).andExpect(jsonPath("$.work.grade").isEmpty());
        }
    }

    // ---- Who can do what ----

    @Test
    void onlyTheAssignmentsInstructorCanGrade() throws Exception {
        Work mine = submittedWork();
        Assignment other = new Assignment("INS999");
        other.title = "TEST other instructor";
        other.courseId = "python";
        other.needsExplanation = true;
        other.status = AssignmentStatus.PUBLISHED;
        other.deadline = Instant.now().plus(1, ChronoUnit.DAYS);
        long theirs = assignments.save(other).id;
        Submission theirWork = new Submission(theirs, "STU004");
        theirWork.status = SubmissionStatus.SUBMITTED;
        theirWork.submittedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        long theirWorkId = submissions.save(theirWork).id;

        String body = body(theirWork.submittedAt.toString(), null, false, "", Map.of());
        // Their assignment, and their submission reached through my assignment.
        for (String path : List.of(INSTRUCTOR + "/" + theirs + "/submissions/" + theirWorkId,
                INSTRUCTOR + "/" + mine.assignment + "/submissions/" + theirWorkId)) {
            asInstructor(put(path + "/grade").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isNotFound());
        }
        asStudent(put(mine.path() + "/grade").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        assertTrue(grades.findBySubmissionId(theirWorkId).isEmpty());
        assertTrue(grades.findBySubmissionId(mine.submission).isEmpty());
    }

    @Test
    void aStudentsDraftWorkCannotBeGraded() throws Exception {
        long assignment = publish();
        Submission draft = submissions.save(new Submission(assignment, "STU004"));

        asInstructor(put(INSTRUCTOR + "/" + assignment + "/submissions/" + draft.id + "/grade")
                .contentType(MediaType.APPLICATION_JSON).content(body(null, null, false, "", Map.of())))
                .andExpect(status().isNotFound());
    }

    @Test
    void anotherStudentsGradeIsNeverShown() throws Exception {
        long assignment = publish();
        Submission other = new Submission(assignment, "STU002");
        other.status = SubmissionStatus.SUBMITTED;
        other.submittedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        other = submissions.save(other);
        Grade grade = new Grade(other.id, "INS001");
        grade.workSubmittedAt = other.submittedAt;
        grade.status = GradeStatus.PUBLISHED;
        grades.save(grade);

        asStudent(get(MINE + "/" + assignment)).andExpect(jsonPath("$.work").isEmpty());
        asStudent(get(MINE))
                .andExpect(jsonPath("$[?(@.id==" + assignment + ")].state").value("NOT_STARTED"));
    }

    // ---- Helpers ----

    private long publish() throws Exception {
        Map<String, Object> assignment = new HashMap<>();
        assignment.put("title", "TEST grading assignment");
        assignment.put("courseId", "robotics");
        assignment.put("instructions", "Build a blinking LED circuit.");
        assignment.put("deadline", Instant.now().plus(7, ChronoUnit.DAYS).toString());
        assignment.put("needsCode", true);
        assignment.put("codeLanguage", "CPP");
        assignment.put("needsExplanation", true);
        assignment.put("needsMedia", false);
        assignment.put("parts", List.of(
                Map.of("name", "Wiring", "description", "One LED", "marks", 25),
                Map.of("name", "Programming", "description", "It blinks", "marks", 35)));
        long id = read(asInstructor(post(INSTRUCTOR).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(assignment))).andExpect(status().isCreated())).get("id").asLong();
        asInstructor(post(INSTRUCTOR + "/" + id + "/publish")).andExpect(status().isOk());
        return id;
    }

    private Work submittedWork() throws Exception {
        long id = publish();
        submit(id, "void loop() {}");
        long submission = submissions.findByAssignmentIdAndStudentId(id, "STU004").orElseThrow().id;
        JsonNode parts = read(asInstructor(get(INSTRUCTOR + "/" + id))).get("parts");
        return new Work(id, submission, parts.get(0).get("id").asLong(), parts.get(1).get("id").asLong());
    }

    private void submit(long assignment, String code) throws Exception {
        asStudent(multipart(MINE + "/" + assignment + "/submit")
                .param("code", code).param("explanation", EXPLANATION).param("ownWork", "true"))
                .andExpect(status().isOk());
    }

    /** As the instructor's page reads it. */
    private String submittedAt(Work work) throws Exception {
        return read(asInstructor(get(work.path()))).get("submittedAt").asText();
    }

    private static Map<Long, Integer> full(Work work) {
        return Map.of(work.wiring, 25, work.code, 35);
    }

    private ResultActions grade(Work work, Long version, boolean publish, String feedback,
                                Map<Long, Integer> marks) throws Exception {
        return gradeAs(work, submittedAt(work), version, publish, feedback, marks);
    }

    private ResultActions gradeAs(Work work, String submittedAt, Long version, boolean publish, String feedback,
                                  Map<Long, Integer> marks) throws Exception {
        return asInstructor(put(work.path() + "/grade").contentType(MediaType.APPLICATION_JSON)
                .content(body(submittedAt, version, publish, feedback, marks)));
    }

    private String body(String submittedAt, Long version, boolean publish, String feedback,
                        Map<Long, Integer> marks) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("workSubmittedAt", submittedAt);
        body.put("version", version);
        body.put("publish", publish);
        body.put("feedback", feedback);
        body.put("marks", marks);
        return json.writeValueAsString(body);
    }

    private void assertSummary(Work work, String state, Integer earned) throws Exception {
        String row = "$[?(@.id==" + work.assignment + ")]";
        asStudent(get(MINE))
                .andExpect(jsonPath(row + ".state").value(state))
                .andExpect(jsonPath(row + ".earnedMarks").value(earned));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private ResultActions asStudent(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return mvc.perform(request.header("X-Demo-User", "student"));
    }

    private ResultActions asInstructor(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return mvc.perform(request.header("X-Demo-User", "instructor"));
    }
}
