package lk.nexora.assessment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
}
