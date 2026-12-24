package lk.nexora.auth;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InstructorApprovalService {

    private final InstructorApplicationRepository applicationRepository;
    private final UserAccountRepository userRepository;

    public InstructorApprovalService(
            InstructorApplicationRepository applicationRepository,
            UserAccountRepository userRepository) {

        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ApplicationInfo> getPendingApplications() {

        return applicationRepository
                .findByStatus(InstructorApplication.Status.PENDING)
                .stream()
                .map(this::toInfo)
                .toList();
    }

    @Transactional
    public ApplicationInfo approve(
            Long applicationId, String adminUsername) {

        UserAccount admin = userRepository
                .findByUsername(adminUsername)
                .filter(account -> account.getRole() == Role.ADMIN)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Admin access required"));

        InstructorApplication application = applicationRepository
                .findForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Application not found"));

        if (application.getStatus()
                != InstructorApplication.Status.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Application is not pending"
            );
        }

        application.approve(admin);

        return toInfo(application);
    }

    private ApplicationInfo toInfo(
            InstructorApplication application) {

        UserAccount instructor = application.getInstructor();

        return new ApplicationInfo(
                application.getId(),
                instructor.getId(),
                instructor.getFullName(),
                instructor.getUsername(),
                application.getSpecialization(),
                application.getStatus().name()
        );
    }

    public record ApplicationInfo(
            Long id,
            Long accountId,
            String fullName,
            String username,
            String specialization,
            String status
    ) {}
}
