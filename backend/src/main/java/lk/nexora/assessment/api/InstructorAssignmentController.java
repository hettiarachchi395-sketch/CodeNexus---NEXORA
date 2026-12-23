package lk.nexora.assessment.api;

import lk.nexora.assessment.dto.AssignmentRequest;
import lk.nexora.assessment.dto.AssignmentSummary;
import lk.nexora.assessment.dto.InstructorAssignmentResponse;
import lk.nexora.assessment.service.AssignmentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assessment/instructor/assignments")
public class InstructorAssignmentController {

    private final AssignmentService service;

    public InstructorAssignmentController(AssignmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<AssignmentSummary> list() {
        return service.myAssignments();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InstructorAssignmentResponse create(@RequestBody AssignmentRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public InstructorAssignmentResponse get(@PathVariable Long id) {
        return service.getMine(id);
    }

    @PutMapping("/{id}")
    public InstructorAssignmentResponse update(@PathVariable Long id, @RequestBody AssignmentRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/publish")
    public InstructorAssignmentResponse publish(@PathVariable Long id) {
        return service.publish(id);
    }
}
