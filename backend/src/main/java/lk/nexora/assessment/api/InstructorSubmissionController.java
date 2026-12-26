package lk.nexora.assessment.api;

import lk.nexora.assessment.dto.SubmissionResponse;
import lk.nexora.assessment.service.SubmissionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Read only: there is no grading yet. */
@RestController
@RequestMapping("/api/assessment/instructor/assignments/{assignmentId}/submissions")
public class InstructorSubmissionController {

    private final SubmissionService service;

    public InstructorSubmissionController(SubmissionService service) {
        this.service = service;
    }

    @GetMapping
    public List<SubmissionResponse.Row> list(@PathVariable Long assignmentId) {
        return service.submitted(assignmentId);
    }

    @GetMapping("/{submissionId}")
    public SubmissionResponse get(@PathVariable Long assignmentId, @PathVariable Long submissionId) {
        return service.submission(assignmentId, submissionId);
    }

    @GetMapping("/{submissionId}/media")
    public ResponseEntity<byte[]> media(@PathVariable Long assignmentId, @PathVariable Long submissionId) {
        return MediaDownload.response(service.submissionMedia(assignmentId, submissionId));
    }
}
