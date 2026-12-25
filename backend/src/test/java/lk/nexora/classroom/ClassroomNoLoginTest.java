package lk.nexora.classroom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Without the demo profile, nobody can read or save classroom work. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:classroom-nologin;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ClassroomNoLoginTest {

    @Autowired
    MockMvc mvc;

    @Test
    void asksTheStudentToSignIn() throws Exception {
        mvc.perform(get("/api/classroom/work"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Please sign in first."));
    }
}
