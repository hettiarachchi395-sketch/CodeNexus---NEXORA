
package lk.nexora.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class InstructorProvisionController {

    private final InstructorProvisionService service;

    public InstructorProvisionController(
            InstructorProvisionService service) {

        this.service = service;
    }

    @PostMapping("/api/admin/instructor-provisions")
    public ResponseEntity<InstructorProvisionService.IssuedInstructor>
            issueInstructor(
                    @Valid @RequestBody IssueRequest request,
                    Authentication authentication) {

        requireAdmin(authentication);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.issue(
                        request.fullName(),
                        request.subject(),
                        authentication.getName()
                ));
    }

    @GetMapping("/api/admin/instructor-provisions")
    public List<InstructorProvisionService.InstructorSummary>
            getInstructors(Authentication authentication) {

        requireAdmin(authentication);

        return service.list();
    }

    @PostMapping("/api/auth/register/instructor")
    public ResponseEntity<?> activateInstructor(
            @Valid @RequestBody ActivateRequest request) {

        Long accountId = service.activate(
                request.registrationId(),
                request.password()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                        "id", accountId,
                        "role", "INSTRUCTOR",
                        "status", "ACTIVE",
                        "message",
                        "Instructor account activated successfully"
                ));
    }

    private void requireAdmin(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED);
        }

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN);
        }
    }

    public record IssueRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Size(max = 150) String subject
    ) {}

    public record ActivateRequest(
            @NotBlank @Size(max = 50) String registrationId,
            @NotBlank @Size(max = 72) String password
    ) {}
}
