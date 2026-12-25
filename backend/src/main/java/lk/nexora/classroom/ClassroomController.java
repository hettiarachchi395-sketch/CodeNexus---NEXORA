package lk.nexora.classroom;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/classroom/work")
public class ClassroomController {

    private static final int MAX_BLOCKS_BYTES = 200_000;

    private final ClassroomService service;
    private final ClassroomStudent student;

    public ClassroomController(ClassroomService service, ClassroomStudent student) {
        this.service = service;
        this.student = student;
    }

    @GetMapping
    public Map<String, JsonNode> load() {
        return service.load(student.id());
    }

    @PutMapping("/python")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void python(@Valid @RequestBody WorkRequests.PythonWork work) {
        service.save(student.id(), WorkKind.PYTHON, work);
    }

    @PutMapping("/blocks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void blocks(@Valid @RequestBody WorkRequests.BlocksWork work) {
        if (!work.blocks().isObject()) {
            throw new ClassroomException(HttpStatus.BAD_REQUEST, "Blocks are not valid.");
        }
        if (work.blocks().toString().getBytes(StandardCharsets.UTF_8).length > MAX_BLOCKS_BYTES) {
            throw new ClassroomException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Your blocks program is too big. The limit is 200 KB.");
        }
        service.save(student.id(), WorkKind.BLOCKS, work);
    }

    @PutMapping("/tasks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void tasks(@Valid @RequestBody WorkRequests.TasksWork work) {
        service.save(student.id(), WorkKind.TASKS, work);
    }

    @PutMapping("/circuit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void circuit(@Valid @RequestBody WorkRequests.CircuitWork work) {
        service.save(student.id(), WorkKind.CIRCUIT, work);
    }
}
