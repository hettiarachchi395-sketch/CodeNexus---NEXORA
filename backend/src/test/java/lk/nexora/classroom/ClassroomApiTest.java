package lk.nexora.classroom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
// An in-memory database, so tests do not need PostgreSQL.
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:classroom;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ClassroomApiTest {

    private static final String WORK = "/api/classroom/work";

    @Autowired
    MockMvc mvc;
    @Autowired
    SavedWorkRepo repo;

    @BeforeEach
    void empty() {
        repo.deleteAll();
    }

    @Test
    void nothingSavedGivesNulls() throws Exception {
        mvc.perform(get(WORK))
                .andExpect(status().isOk())
                .andExpect(content().json(
                        "{\"python\":null,\"blocks\":null,\"tasks\":null,\"circuit\":null}", true));
    }

    @Test
    void savesAndLoadsAllFourKinds() throws Exception {
        send("python", "{\"code\":\"print('ආයුබෝවන්')\\n\"}").andExpect(status().isNoContent());
        send("blocks", "{\"blocks\":{\"blocks\":{\"languageVersion\":0}}}").andExpect(status().isNoContent());
        send("tasks", "{\"done\":[\"count-to-10\"]}").andExpect(status().isNoContent());
        send("circuit", "{\"parts\":[{\"id\":\"led1\",\"type\":\"led\",\"x\":10,\"y\":20}],"
                + "\"wires\":[{\"id\":\"wire1\",\"from\":\"led1.anode\",\"to\":\"led1.cathode\"}],"
                + "\"program\":\"blink\"}").andExpect(status().isNoContent());

        mvc.perform(get(WORK))
                .andExpect(jsonPath("$.python.code").value("print('ආයුබෝවන්')\n"))
                .andExpect(jsonPath("$.blocks.blocks.blocks.languageVersion").value(0))
                .andExpect(jsonPath("$.tasks.done[0]").value("count-to-10"))
                .andExpect(jsonPath("$.circuit.parts[0].x").value(10.0))
                .andExpect(jsonPath("$.circuit.wires[0].from").value("led1.anode"))
                .andExpect(jsonPath("$.circuit.program").value("blink"));
    }

    @Test
    void savingAgainChangesTheSameRow() throws Exception {
        send("python", "{\"code\":\"one\"}");
        send("python", "{\"code\":\"two\"}");

        assertEquals(1, repo.count());
        assertEquals(DemoClassroomStudent.ID, repo.findAll().get(0).studentId);
        mvc.perform(get(WORK)).andExpect(jsonPath("$.python.code").value("two"));
    }

    @Test
    void anotherStudentsWorkIsNotShown() throws Exception {
        SavedWork other = new SavedWork("someone-else", WorkKind.PYTHON);
        other.content = "{\"code\":\"secret\"}";
        other.updatedAt = java.time.Instant.now();
        repo.save(other);

        mvc.perform(get(WORK)).andExpect(jsonPath("$.python").doesNotExist());
    }

    @Test
    void rejectsBadDataWithAClearMessage() throws Exception {
        rejected("python", "{\"code\":\"" + "a".repeat(20001) + "\"}",
                400, "Code is too long. The limit is 20,000 characters.");
        rejected("python", "{}", 400, "Code is missing.");
        rejected("python", "not json", 400, "The request has missing or invalid data.");
        rejected("blocks", "{\"blocks\":[]}", 400, "Blocks are not valid.");
        rejected("blocks", "{\"blocks\":{\"a\":\"" + "b".repeat(200_001) + "\"}}",
                413, "Your blocks program is too big. The limit is 200 KB.");
        rejected("tasks", "{\"done\":[\"bad id!\"]}", 400, "A task ID is not valid.");
        rejected("tasks", "{\"done\":[" + "\"a\",".repeat(50) + "\"a\"]}",
                400, "Too many finished tasks. The limit is 50.");
        rejected("circuit", "{\"parts\":[{\"id\":\"m1\",\"type\":\"motor\",\"x\":1,\"y\":1}],"
                + "\"wires\":[],\"program\":\"on\"}", 400, "Unknown part type.");
        rejected("circuit", "{\"parts\":[],\"wires\":[],\"program\":\"fast\"}",
                400, "Unknown pin 13 program.");
        rejected("python", "{\"code\":\"" + "a".repeat(ClassroomSizeFilter.MAX_BYTES) + "\"}",
                413, "This work is too large to save.");

        assertEquals(0, repo.count());
    }

    private ResultActions send(String kind, String body) throws Exception {
        return mvc.perform(put(WORK + "/" + kind)
                .contentType(MediaType.APPLICATION_JSON)
                .characterEncoding("UTF-8")
                .content(body));
    }

    private void rejected(String kind, String body, int code, String message) throws Exception {
        send(kind, body)
                .andExpect(status().is(code))
                .andExpect(jsonPath("$.error").value(message));
    }
}
