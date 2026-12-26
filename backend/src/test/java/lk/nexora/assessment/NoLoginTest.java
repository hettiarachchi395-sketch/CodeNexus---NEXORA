package lk.nexora.assessment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Without the demo profile, the demo header must not let anyone in. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NoLoginTest {

    @Autowired
    MockMvc mvc;

    @Test
    void demoHeaderDoesNotWorkOutsideDemoMode() throws Exception {
        mvc.perform(get("/api/assessment/instructor/quizzes").header("X-Demo-User", "instructor"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/assessment/student/quizzes/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void theAttemptApisAreClosedOutsideDemoMode() throws Exception {
        String quizzes = "/api/assessment/student/quizzes";
        String attempt = quizzes + "/1/attempt";

        for (var request : List.of(
                get(quizzes),
                post(attempt),
                get(attempt),
                put(attempt + "/answers/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectedOption\":1,\"markedForReview\":false}"),
                post(attempt + "/submit"),
                get("/api/assessment/student/topic-scores"))) {
            mvc.perform(request.header("X-Demo-User", "student")).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void theAssignmentApisAreClosedOutsideDemoMode() throws Exception {
        String assignments = "/api/assessment/instructor/assignments";

        for (var request : List.of(
                get(assignments),
                get(assignments + "/1"),
                post(assignments).contentType(MediaType.APPLICATION_JSON).content("{}"),
                put(assignments + "/1").contentType(MediaType.APPLICATION_JSON).content("{}"),
                post(assignments + "/1/publish"))) {
            mvc.perform(request.header("X-Demo-User", "instructor")).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void theSubmissionApisAreClosedOutsideDemoMode() throws Exception {
        String mine = "/api/assessment/student/assignments";
        String submitted = "/api/assessment/instructor/assignments/1/submissions";

        for (var request : List.of(
                get(mine),
                get(mine + "/1"),
                multipart(mine + "/1/draft"),
                multipart(mine + "/1/submit"),
                get(mine + "/1/media"))) {
            mvc.perform(request.header("X-Demo-User", "student")).andExpect(status().isUnauthorized());
        }
        for (var request : List.of(get(submitted), get(submitted + "/1"), get(submitted + "/1/media"))) {
            mvc.perform(request.header("X-Demo-User", "instructor")).andExpect(status().isUnauthorized());
        }
    }
}
