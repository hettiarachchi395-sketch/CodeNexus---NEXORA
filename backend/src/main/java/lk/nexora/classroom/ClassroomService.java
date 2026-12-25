package lk.nexora.classroom;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class ClassroomService {

    private final SavedWorkRepo repo;
    private final ObjectMapper json;

    public ClassroomService(SavedWorkRepo repo, ObjectMapper json) {
        this.repo = repo;
        this.json = json;
    }

    /** All saved work of one student. A kind that was never saved is null. */
    @Transactional(readOnly = true)
    public Map<String, JsonNode> load(String studentId) {
        Map<String, JsonNode> work = new LinkedHashMap<>();
        for (WorkKind kind : WorkKind.values()) {
            work.put(name(kind), null);
        }
        for (SavedWork row : repo.findByStudentId(studentId)) {
            try {
                work.put(name(row.kind), json.readTree(row.content));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Saved work is damaged, row " + row.id, e);
            }
        }
        return work;
    }

    /** Adds the row the first time, and changes it after that. */
    @Transactional
    public void save(String studentId, WorkKind kind, Object work) {
        SavedWork row = repo.findByStudentIdAndKind(studentId, kind)
                .orElseGet(() -> new SavedWork(studentId, kind));
        try {
            row.content = json.writeValueAsString(work);
        } catch (JsonProcessingException e) {
            throw new ClassroomException(HttpStatus.BAD_REQUEST, "This work could not be saved.");
        }
        row.updatedAt = Instant.now();
        repo.save(row);
    }

    private static String name(WorkKind kind) {
        return kind.name().toLowerCase(Locale.ROOT);
    }
}
