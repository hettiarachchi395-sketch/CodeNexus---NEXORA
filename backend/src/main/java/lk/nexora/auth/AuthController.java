package lk.nexora.auth;

import jakarta.validation.Valid;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegistrationService registrationService;

    public AuthController(
            RegistrationService registrationService) {

        this.registrationService = registrationService;
    }

    @PostMapping("/register/parent")
    public ResponseEntity<?> registerParent(
            @Valid @RequestBody ParentRegistrationRequest request) {

        Long accountId =
                registrationService.registerParent(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        "id", accountId,
                        "message", "Parent account created successfully",
                        "role", "PARENT",
                        "childLinkStatus", "PENDING"
                ));
    }

    @PostMapping("/register/student")
    public ResponseEntity<?> registerStudent(
            @Valid @RequestBody StudentRegistrationRequest request) {

        Long accountId =
                registrationService.registerStudent(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        "id", accountId,
                        "message", "Student account created successfully",
                        "role", "STUDENT",
                        "parentLinkStatus", "PENDING"
                ));
    }
    @PostMapping("/register/admin")
public ResponseEntity<?> registerAdmin(
        @Valid @RequestBody AdminRegistrationRequest request) {

    Long accountId =
            registrationService.registerAdmin(request);

    return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(Map.of(
                    "id", accountId,
                    "message", "Admin account created successfully",
                    "role", "ADMIN"
            ));
}
@PostMapping("/register/instructor")
public ResponseEntity<?> registerInstructor(
        @Valid @RequestBody InstructorRegistrationRequest request) {

    Long accountId =
            registrationService.registerInstructor(request);

    return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(Map.of(
                    "id", accountId,
                    "message", "Instructor application submitted successfully",
                    "role", "INSTRUCTOR",
                    "status", "PENDING"
            ));
}
}