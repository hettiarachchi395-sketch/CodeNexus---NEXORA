package lk.nexora.assessment.api;

import lk.nexora.assessment.dto.GradeRequest;
import lk.nexora.assessment.dto.GradeResponse;
import lk.nexora.assessment.dto.SubmissionResponse;
import lk.nexora.assessment.service.GradeService;
import lk.nexora.assessment.service.SubmissionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Submitted work of the instructor's own assignments, and its grade. */
@RestController
@RequestMapping("/api/assessment/instructor/assignments/{assignmentId}/submissions")
public class InstructorSubmissionController {

    private final SubmissionService service;

    private final GradeService grades;

    public InstructorSubmissionController(SubmissionService service, GradeService grades) {
        this.service = service;
        this.grades = grades;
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

    @PutMapping("/{submissionId}/grade")
    public GradeResponse grade(@PathVariable Long assignmentId, @PathVariable Long submissionId,
                               @RequestBody GradeRequest request) {
        return grades.save(assignmentId, submissionId, request);
    }
}
