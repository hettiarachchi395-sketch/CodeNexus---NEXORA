package lk.nexora.assessment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.nexora.assessment.model.Assignment;
import lk.nexora.assessment.model.AssignmentStatus;
import lk.nexora.assessment.model.Submission;
import lk.nexora.assessment.model.SubmissionStatus;
import lk.nexora.assessment.repo.AssignmentRepo;
import lk.nexora.assessment.repo.SubmissionMediaRepo;
import lk.nexora.assessment.repo.SubmissionRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Handing in assignments. Runs on H2 by default, and also on a real PostgreSQL when
 * SPRING_DATASOURCE_URL points to an empty test database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class SubmissionApiTest {

    private static final String MINE = "/api/assessment/student/assignments";
    private static final String INSTRUCTOR = "/api/assessment/instructor/assignments";
    private static final String EXPLANATION = "HIGH turns the LED on and LOW turns it off.";
    private static final int MAX_BYTES = 20 * 1024 * 1024;

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    AssignmentRepo assignments;
    @Autowired
    SubmissionRepo submissions;
    @Autowired
    SubmissionMediaRepo media;
    @Autowired
    TransactionTemplate transaction;
    @LocalServerPort
    int port;

    // ---- Draft, submit, replace ----

    @Test
    void savesADraftThenSubmitsIt() throws Exception {
        long id = publish(true, true, true);
        asStudent(get(MINE + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parts.length()").value(1))
                .andExpect(jsonPath("$.open").value(true))
                .andExpect(jsonPath("$.work").isEmpty());
        assertState(id, "NOT_STARTED");

        // Unfinished, and with the two-character new lines that browsers send.
        send(draft(id).file(photo("circuit.jpg", jpg(1))).param("code", "void setup() {\r\n}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.work.status").value("DRAFT"))
                .andExpect(jsonPath("$.work.code").value("void setup() {\n}"))
                .andExpect(jsonPath("$.work.media.type").value("image/jpeg"));
        assertState(id, "DRAFT");

        // The file saved with the draft is kept, so it is not sent again.
        send(submit(id).param("code", "void loop() {}").param("explanation", EXPLANATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.work.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.work.submittedAt").isNotEmpty())
                .andExpect(jsonPath("$.work.media.name").value("circuit.jpg"));
        assertState(id, "SUBMITTED");
        asStudent(get(MINE + "/" + id + "/media"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(jpg(1)));
    }

    @Test
    void replacesSubmittedWorkBeforeTheDeadlineButNotWithADraft() throws Exception {
        long id = publish(true, true, true);
        send(complete(submit(id)).file(photo("first.jpg", jpg(1)))).andExpect(status().isOk());

        send(draft(id).param("code", "half finished")).andExpect(status().isConflict());

        send(submit(id).file(photo("second.png", png()))
                .param("code", "second").param("explanation", EXPLANATION + " Again."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.work.code").value("second"))
                .andExpect(jsonPath("$.work.media.type").value("image/png"));
        asStudent(get(MINE + "/" + id + "/media")).andExpect(content().bytes(png()));
        assertEquals(1, rows(id).size());
    }

    @Test
    void aRefusedReplacementChangesNothing() throws Exception {
        long id = publish(true, true, true);
        send(complete(submit(id)).file(photo("first.jpg", jpg(1)))).andExpect(status().isOk());

        send(submit(id).file(photo("new.png", png())).param("code", " ").param("explanation", EXPLANATION))
                .andExpect(status().isBadRequest());

        asStudent(get(MINE + "/" + id)).andExpect(jsonPath("$.work.media.name").value("first.jpg"));
        asStudent(get(MINE + "/" + id + "/media")).andExpect(content().bytes(jpg(1)));
    }

    // ---- Deadline ----

    @Test
    void locksTheWorkAfterTheDeadline() throws Exception {
        long sent = publish(true, true, false);
        long drafted = publish(true, true, false);
        long untouched = publish(true, true, false);
        send(complete(submit(sent))).andExpect(status().isOk());
        send(draft(drafted).param("code", "half")).andExpect(status().isOk());
        for (long id : new long[]{sent, drafted, untouched}) {
            closeNow(id);
        }

        send(complete(submit(sent))).andExpect(status().isConflict());
        send(draft(drafted).param("code", "late")).andExpect(status().isConflict());
        send(complete(submit(untouched))).andExpect(status().isConflict());

        assertState(sent, "SUBMITTED");
        assertState(drafted, "CLOSED");
        assertState(untouched, "CLOSED");
        asStudent(get(MINE + "/" + drafted))
                .andExpect(jsonPath("$.open").value(false))
                .andExpect(jsonPath("$.work.code").value("half"));
    }

    // ---- Required and unasked items ----

    @ParameterizedTest
    @ValueSource(strings = {"noCode", "noExplanation", "shortExplanation", "noMedia", "notOwnWork",
            "longCode", "longExplanation"})
    void doesNotSubmitIncompleteWork(String problem) throws Exception {
        long id = publish(true, true, true);
        String code = "void loop() {}";
        String explanation = EXPLANATION;
        boolean withPhoto = true;
        String own = "true";
        switch (problem) {
            case "noCode" -> code = "  \n ";
            case "noExplanation" -> explanation = "";
            case "shortExplanation" -> explanation = "Too short.";
            case "noMedia" -> withPhoto = false;
            case "notOwnWork" -> own = "false";
            case "longCode" -> code = "x".repeat(20001);
            case "longExplanation" -> explanation = "x".repeat(5001);
            default -> throw new IllegalArgumentException(problem);
        }
        var request = upload(MINE + "/" + id + "/submit");
        request.param("code", code).param("explanation", explanation).param("ownWork", own);
        if (withPhoto) {
            request.file(photo("a.jpg", jpg(1)));
        }

        send(request).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isNotEmpty());
        assertTrue(rows(id).isEmpty());
    }

    @Test
    void onlyAcceptsWhatTheInstructorAskedFor() throws Exception {
        long id = publish(false, true, false);

        send(draft(id).param("code", "print(1)")).andExpect(status().isBadRequest());
        send(draft(id).file(photo("a.jpg", jpg(1)))).andExpect(status().isBadRequest());
        send(submit(id).param("explanation", EXPLANATION)).andExpect(status().isOk());

        long codeOnly = publish(true, false, false);
        send(draft(codeOnly).param("explanation", EXPLANATION)).andExpect(status().isBadRequest());
        send(submit(codeOnly).param("code", "print(1)")).andExpect(status().isOk());
    }

    // ---- Files ----

    @ParameterizedTest
    @ValueSource(strings = {"jpg:image/jpeg", "png:image/png", "webp:image/webp", "mp4:video/mp4",
            "mov:video/quicktime", "webm:video/webm"})
    void findsTheRealTypeOfAFile(String kindAndType) throws Exception {
        String[] parts = kindAndType.split(":");
        long id = publish(false, false, true);
        // The browser says it is something else. The server looks at the bytes.
        var file = new MockMultipartFile("media", "file." + parts[0], "text/html", sample(parts[0]));

        send(draft(id).file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.work.media.type").value(parts[1]));
    }

    @ParameterizedTest
    @ValueSource(strings = {"text", "heic", "matroska", "empty", "tooLarge"})
    void rejectsOtherFiles(String kind) throws Exception {
        long id = publish(false, false, true);
        byte[] bytes = switch (kind) {
            case "text" -> "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);
            case "heic" -> ascii("\0\0\0\30ftypheic\0\0\0\0");
            case "matroska" -> join(new byte[]{0x1A, 0x45, (byte) 0xDF, (byte) 0xA3}, ascii("matroska"));
            case "empty" -> new byte[0];
            case "tooLarge" -> jpg(MAX_BYTES + 1);
            default -> throw new IllegalArgumentException(kind);
        };
        var file = new MockMultipartFile("media", "photo.jpg", "image/jpeg", bytes);

        send(draft(id).file(file))
                .andExpect(status().is(kind.equals("tooLarge") ? 413 : 400))
                .andExpect(jsonPath("$.error").isNotEmpty());
        assertTrue(rows(id).isEmpty());
    }

    @Test
    void storesAndReturnsAFileOfExactlyTwentyMegabytes() throws Exception {
        long id = publish(false, false, true);
        byte[] bytes = jpg(MAX_BYTES);
        bytes[MAX_BYTES - 1] = 42;

        send(submit(id).file(photo("big.jpg", bytes)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.work.media.size").value(MAX_BYTES));

        MvcResult result = asStudent(get(MINE + "/" + id + "/media")).andReturn();
        assertArrayEquals(bytes, result.getResponse().getContentAsByteArray());
    }

    /** MockMvc skips the server's upload limit, so this one sends a real HTTP request. */
    @Test
    void theRealServerRefusesATooLargeUploadWithAMessage() throws Exception {
        long id = publish(false, false, true);
        String boundary = "test-boundary";
        var body = new ByteArrayOutputStream();
        body.write(ascii("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"media\"; filename=\"big.jpg\"\r\n"
                + "Content-Type: image/jpeg\r\n\r\n"));
        body.write(jpg(MAX_BYTES + 2 * 1024 * 1024));
        body.write(ascii("\r\n--" + boundary + "--\r\n"));
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + MINE + "/" + id + "/draft"))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build();

        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(413, response.statusCode());
        assertTrue(response.body().contains("at most 20 MB"), response.body());
        assertTrue(rows(id).isEmpty());
    }

    // ---- Who can see what ----

    @Test
    void theInstructorSeesSubmittedWorkButNotDrafts() throws Exception {
        long id = publish(true, true, true);
        send(complete(draft(id)).file(photo("a.jpg", jpg(1)))).andExpect(status().isOk());
        long submissionId = rows(id).get(0).id;
        String list = INSTRUCTOR + "/" + id + "/submissions";

        asInstructor(get(list)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        asInstructor(get(list + "/" + submissionId)).andExpect(status().isNotFound());
        asInstructor(get(list + "/" + submissionId + "/media")).andExpect(status().isNotFound());

        send(complete(submit(id))).andExpect(status().isOk());

        asInstructor(get(list))
                .andExpect(jsonPath("$[0].id").value(submissionId))
                .andExpect(jsonPath("$[0].studentName").value("Alex Fernando"));
        asInstructor(get(list + "/" + submissionId))
                .andExpect(jsonPath("$.explanation").value(EXPLANATION))
                .andExpect(jsonPath("$.media.name").value("a.jpg"));
        asInstructor(get(list + "/" + submissionId + "/media")).andExpect(content().bytes(jpg(1)));
    }

    @Test
    void anotherInstructorsAssignmentStaysClosed() throws Exception {
        long mine = publish(false, true, false);
        send(submit(mine).param("explanation", EXPLANATION)).andExpect(status().isOk());
        long myWork = rows(mine).get(0).id;

        Assignment other = new Assignment("INS999");
        other.title = "TEST other instructor";
        other.courseId = "python";
        other.needsExplanation = true;
        other.status = AssignmentStatus.PUBLISHED;
        other.deadline = Instant.now().plus(1, ChronoUnit.DAYS);
        long theirs = assignments.save(other).id;
        Submission theirWork = new Submission(theirs, "STU004");
        theirWork.status = SubmissionStatus.SUBMITTED;
        theirWork.submittedAt = Instant.now();
        long theirWorkId = submissions.save(theirWork).id;

        String list = INSTRUCTOR + "/" + theirs + "/submissions";
        asInstructor(get(list)).andExpect(status().isNotFound());
        asInstructor(get(list + "/" + theirWorkId)).andExpect(status().isNotFound());
        asInstructor(get(list + "/" + theirWorkId + "/media")).andExpect(status().isNotFound());
        // Their submission cannot be reached through my assignment, or mine through theirs.
        asInstructor(get(INSTRUCTOR + "/" + mine + "/submissions/" + theirWorkId)).andExpect(status().isNotFound());
        asInstructor(get(list + "/" + myWork)).andExpect(status().isNotFound());
    }

    @Test
    void anotherStudentsWorkIsNeverShown() throws Exception {
        long id = publish(false, true, false);
        Submission other = new Submission(id, "STU002");
        other.explanation = "TEST work of another student";
        submissions.save(other);

        asStudent(get(MINE + "/" + id)).andExpect(jsonPath("$.work").isEmpty());
        assertState(id, "NOT_STARTED");
    }

    @Test
    void eachRoleStaysOnItsOwnSide() throws Exception {
        long id = publish(false, true, false);

        asInstructor(get(MINE)).andExpect(status().isForbidden());
        asInstructor(get(MINE + "/" + id)).andExpect(status().isForbidden());
        asInstructor(submit(id).param("explanation", EXPLANATION)).andExpect(status().isForbidden());
        asStudent(get(INSTRUCTOR + "/" + id + "/submissions")).andExpect(status().isForbidden());
        asStudent(get(INSTRUCTOR + "/" + id + "/submissions/1")).andExpect(status().isForbidden());
    }

    @Test
    void draftAssignmentsAreHiddenFromStudents() throws Exception {
        long id = create(false, true, false);

        asStudent(get(MINE + "/" + id)).andExpect(status().isNotFound());
        send(submit(id).param("explanation", EXPLANATION)).andExpect(status().isNotFound());
        asStudent(get(MINE)).andExpect(jsonPath("$[?(@.id==" + id + ")]").isEmpty());
    }

    // ---- Two requests at once ----

    @Test
    void twoFirstSavesAtOnceMakeOnlyOneRow() throws Exception {
        for (int round = 0; round < 10; round++) {
            long id = publish(false, true, false);

            List<Integer> statuses = atTheSameTime(
                    () -> draft(id).param("explanation", "from the first tab"),
                    () -> draft(id).param("explanation", "from the second tab"));

            // The loser is told to try again. It must never be a server error.
            assertTrue(statuses.contains(200), statuses.toString());
            assertTrue(statuses.stream().allMatch(s -> s == 200 || s == 409), statuses.toString());
            assertEquals(1, rows(id).size());
        }
    }

    @Test
    void twoReplacementsAtOnceNeverMixTheirWork() throws Exception {
        long id = publish(true, false, true);
        send(submit(id).file(photo("start.jpg", jpg(1))).param("code", "start")).andExpect(status().isOk());

        for (int round = 0; round < 10; round++) {
            List<Integer> statuses = atTheSameTime(
                    () -> submit(id).file(photo("a.jpg", jpg(2000))).param("code", "jpg"),
                    () -> submit(id).file(photo("b.png", png())).param("code", "png"));

            assertEquals(List.of(200, 200), statuses);
            Submission saved = rows(id).get(0);
            boolean isJpg = saved.code.equals("jpg");
            assertEquals(isJpg ? "image/jpeg" : "image/png", saved.mediaType);
            assertArrayEquals(isJpg ? jpg(2000) : png(), media.findById(saved.id).orElseThrow().data);
        }
    }

    // ---- Helpers ----

    private List<Integer> atTheSameTime(Callable<AbstractMockHttpServletRequestBuilder<?>> first,
                                        Callable<AbstractMockHttpServletRequestBuilder<?>> second) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CyclicBarrier together = new CyclicBarrier(2);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (var request : List.of(first, second)) {
                results.add(pool.submit(() -> {
                    AbstractMockHttpServletRequestBuilder<?> built = request.call();
                    together.await();
                    return mvc.perform(built).andReturn().getResponse().getStatus();
                }));
            }
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : results) {
                statuses.add(result.get(30, TimeUnit.SECONDS));
            }
            return statuses;
        } finally {
            pool.shutdownNow();
        }
    }

    private long create(boolean code, boolean explanation, boolean photo) throws Exception {
        Map<String, Object> assignment = new HashMap<>();
        assignment.put("title", "TEST submission assignment");
        assignment.put("courseId", "robotics");
        assignment.put("instructions", "Build a blinking LED circuit.");
        assignment.put("deadline", Instant.now().plus(7, ChronoUnit.DAYS).toString());
        assignment.put("needsCode", code);
        assignment.put("codeLanguage", code ? "CPP" : null);
        assignment.put("needsExplanation", explanation);
        assignment.put("needsMedia", photo);
        assignment.put("parts", List.of(Map.of("name", "Wiring", "description", "One LED", "marks", 25)));
        String body = asInstructor(post(INSTRUCTOR).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(assignment)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode created = json.readTree(body);
        return created.get("id").asLong();
    }

    private long publish(boolean code, boolean explanation, boolean photo) throws Exception {
        long id = create(code, explanation, photo);
        asInstructor(post(INSTRUCTOR + "/" + id + "/publish")).andExpect(status().isOk());
        return id;
    }

    private void closeNow(long assignmentId) {
        transaction.executeWithoutResult(status ->
                assignments.findById(assignmentId).orElseThrow().deadline = Instant.now().minusSeconds(1));
    }

    private List<Submission> rows(long assignmentId) {
        return submissions.findAll().stream().filter(s -> s.assignmentId == assignmentId).toList();
    }

    private void assertState(long assignmentId, String state) throws Exception {
        asStudent(get(MINE))
                .andExpect(jsonPath("$[?(@.id==" + assignmentId + ")].state").value(state));
    }

    private static MockMultipartHttpServletRequestBuilder upload(String path) {
        return multipart(path);
    }

    private static MockMultipartHttpServletRequestBuilder draft(long id) {
        return upload(MINE + "/" + id + "/draft");
    }

    private static MockMultipartHttpServletRequestBuilder submit(long id) {
        var request = upload(MINE + "/" + id + "/submit");
        request.param("ownWork", "true");
        return request;
    }

    private static MockMultipartHttpServletRequestBuilder complete(MockMultipartHttpServletRequestBuilder request) {
        request.param("code", "void loop() {}").param("explanation", EXPLANATION);
        return request;
    }

    private static MockMultipartFile photo(String name, byte[] bytes) {
        return new MockMultipartFile("media", name, "application/octet-stream", bytes);
    }

    private ResultActions send(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return asStudent(request);
    }

    private ResultActions asStudent(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return mvc.perform(request.header("X-Demo-User", "student"));
    }

    private ResultActions asInstructor(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return mvc.perform(request.header("X-Demo-User", "instructor"));
    }

    private static byte[] jpg(int size) {
        byte[] bytes = new byte[Math.max(size, 4)];
        bytes[0] = (byte) 0xFF;
        bytes[1] = (byte) 0xD8;
        bytes[2] = (byte) 0xFF;
        return bytes;
    }

    private static byte[] png() {
        return new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};
    }

    private static byte[] sample(String kind) {
        return switch (kind) {
            case "jpg" -> jpg(16);
            case "png" -> png();
            case "webp" -> ascii("RIFF\0\0\0\0WEBPVP8 ");
            case "mp4" -> ascii("\0\0\0\30ftypisom\0\0\0\0");
            case "mov" -> ascii("\0\0\0\24ftypqt  \0\0\0\0");
            case "webm" -> join(new byte[]{0x1A, 0x45, (byte) 0xDF, (byte) 0xA3}, ascii("B\u0082\u0084webm"));
            default -> throw new IllegalArgumentException(kind);
        };
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static byte[] join(byte[] first, byte[] second) {
        byte[] both = Arrays.copyOf(first, first.length + second.length);
        System.arraycopy(second, 0, both, first.length, second.length);
        return both;
    }
}
