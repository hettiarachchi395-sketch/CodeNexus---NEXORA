package lk.nexora.classroom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Without the demo profile, the demo header and the demo user list do nothing. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:liveclass-nologin;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class LiveClassNoLoginTest {

    @Autowired
    MockMvc mvc;

    @Test
    void theDemoHeaderDoesNotSignAnyoneIn() throws Exception {
        mvc.perform(get("/api/classroom/classes").header("X-Demo-User", "student"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/classroom/classes/1/join").header("X-Demo-User", "student"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void thereIsNoDemoUserList() throws Exception {
        mvc.perform(get("/api/classroom/demo-users"))
                .andExpect(status().isNotFound());
    }
}
