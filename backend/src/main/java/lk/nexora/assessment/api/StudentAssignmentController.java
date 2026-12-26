package lk.nexora.assessment.api;

import lk.nexora.assessment.dto.StudentAssignmentResponse;
import lk.nexora.assessment.dto.StudentAssignmentSummary;
import lk.nexora.assessment.service.SubmissionService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Saving and submitting are form uploads, so the text and the file arrive together. */
@RestController
@RequestMapping("/api/assessment/student/assignments")
public class StudentAssignmentController {

    private final SubmissionService service;

    public StudentAssignmentController(SubmissionService service) {
        this.service = service;
    }

    @GetMapping
    public List<StudentAssignmentSummary> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public StudentAssignmentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping(value = "/{id}/draft", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StudentAssignmentResponse saveDraft(@PathVariable Long id,
                                               @RequestParam(defaultValue = "") String code,
                                               @RequestParam(defaultValue = "") String explanation,
                                               @RequestParam(required = false) MultipartFile media) {
        return service.saveDraft(id, code, explanation, media);
    }

    @PostMapping(value = "/{id}/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StudentAssignmentResponse submit(@PathVariable Long id,
                                            @RequestParam(defaultValue = "") String code,
                                            @RequestParam(defaultValue = "") String explanation,
                                            @RequestParam(required = false) MultipartFile media,
                                            @RequestParam(defaultValue = "false") boolean ownWork) {
        return service.submit(id, code, explanation, media, ownWork);
    }

    @GetMapping("/{id}/media")
    public ResponseEntity<byte[]> media(@PathVariable Long id) {
        return MediaDownload.response(service.myMedia(id));
    }
}
