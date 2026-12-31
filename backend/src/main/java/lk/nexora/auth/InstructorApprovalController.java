package lk.nexora.auth;

import java.util.List;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/instructor-applications")
public class InstructorApprovalController {

    private final InstructorApprovalService approvalService;

    public InstructorApprovalController(
            InstructorApprovalService approvalService) {

        this.approvalService = approvalService;
    }

    @GetMapping
    public List<InstructorApprovalService.ApplicationInfo>
            getPendingApplications() {

        return approvalService.getPendingApplications();
    }
}