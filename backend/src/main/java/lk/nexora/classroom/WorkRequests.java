package lk.nexora.classroom;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/** What the browser sends, with the size limits. */
public final class WorkRequests {

    private static final String ID = "[A-Za-z0-9_.-]{1,60}";

    private WorkRequests() {
    }

    public record PythonWork(
            @NotNull(message = "Code is missing.")
            @Size(max = 20000, message = "Code is too long. The limit is 20,000 characters.")
            String code) {
    }

    public record BlocksWork(@NotNull(message = "Blocks are missing.") JsonNode blocks) {
    }

    public record TasksWork(
            @NotNull(message = "The task list is missing.")
            @Size(max = 50, message = "Too many finished tasks. The limit is 50.")
            List<@NotNull(message = "A task ID is empty.")
                 @Pattern(regexp = ID, message = "A task ID is not valid.") String> done) {
    }

    public record CircuitWork(
            @NotNull(message = "Parts are missing.")
            @Size(max = 100, message = "Too many parts. The limit is 100.")
            List<@NotNull(message = "A part is empty.") @Valid Part> parts,

            @NotNull(message = "Wires are missing.")
            @Size(max = 200, message = "Too many wires. The limit is 200.")
            List<@NotNull(message = "A wire is empty.") @Valid Wire> wires,

            @NotNull(message = "The program is missing.")
            @Pattern(regexp = "blink|on", message = "Unknown pin 13 program.")
            String program) {
    }

    public record Part(
            @NotNull(message = "A part has no ID.")
            @Pattern(regexp = ID, message = "A part ID is not valid.")
            String id,

            @NotNull(message = "A part has no type.")
            @Pattern(regexp = "arduino|battery|resistor|led|button", message = "Unknown part type.")
            String type,

            @NotNull(message = "A part has no position.")
            @Min(value = -10000, message = "A part is outside the board.")
            @Max(value = 10000, message = "A part is outside the board.")
            Double x,

            @NotNull(message = "A part has no position.")
            @Min(value = -10000, message = "A part is outside the board.")
            @Max(value = 10000, message = "A part is outside the board.")
            Double y) {
    }

    public record Wire(
            @NotNull(message = "A wire has no ID.")
            @Pattern(regexp = ID, message = "A wire ID is not valid.")
            String id,

            @NotNull(message = "A wire has no start.")
            @Pattern(regexp = ID, message = "A wire start is not valid.")
            String from,

            @NotNull(message = "A wire has no end.")
            @Pattern(regexp = ID, message = "A wire end is not valid.")
            String to) {
    }
}
