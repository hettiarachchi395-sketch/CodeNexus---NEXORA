package lk.nexora.assessment;

import lk.nexora.repo.XpAwardRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The course leaderboard with text student IDs. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class LeaderboardApiTest {

    private static final String ME = "$.rankings[?(@.isMe == true)].studentId";

    @Autowired
    MockMvc mvc;
    @Autowired
    XpAwardRepo awards;
    @Autowired
    @Qualifier("seed")
    CommandLineRunner seed;

    @Test
    void ownRowIsMarked() throws Exception {
        mvc.perform(get("/api/leaderboards/robotics"))
                .andExpect(jsonPath(ME).value("STU004"))
                .andExpect(jsonPath("$.myRank").isNumber());
        mvc.perform(get("/api/leaderboards/robotics?studentId=STU002"))
                .andExpect(jsonPath(ME).value("STU002"));
    }

    @Test
    void quizXpIsCounted() throws Exception {
        long before = myXp();
        String result = """
                {"attemptId":"%s","courseId":"robotics","studentId":"STU004","correctAnswers":4,"totalQuestions":5}
                """.formatted(UUID.randomUUID());

        mvc.perform(post("/api/demo/quiz-results").contentType(MediaType.APPLICATION_JSON).content(result))
                .andExpect(jsonPath("$.xpAwarded").value(40));

        assertEquals(before + 40, myXp());
    }

    @Test
    void seedingAgainAddsNoXp() throws Exception {
        long rows = awards.count();

        seed.run();

        assertEquals(rows, awards.count());
        // The key used before the IDs became text. An existing database already holds it.
        assertTrue(awards.existsByAttemptId("seed-robotics-4"));
    }

    private long myXp() throws Exception {
        String body = mvc.perform(get("/api/leaderboards/robotics")).andReturn().getResponse().getContentAsString();
        return ((Number) com.jayway.jsonpath.JsonPath.read(body, "$.myXp")).longValue();
    }
}
