
package lk.nexora.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth/profile")
public class ProfileController {

    private final UserAccountRepository userRepository;

    public ProfileController(
            UserAccountRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ProfileResponse getProfile(
            Authentication authentication) {

        UserAccount account = userRepository
                .findByUsername(getUsername(authentication))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED));

        return toResponse(account);
    }

    @PostMapping
    @Transactional
    public ProfileResponse updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication) {

        String fullName = request.fullName().strip();

        if (fullName.isBlank()
                || fullName.codePoints()
                    .anyMatch(Character::isISOControl)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid full name");
        }

        UserAccount account = userRepository
                .findByUsernameForUpdate(
                        getUsername(authentication))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED));

        account.updateFullName(fullName);

        userRepository.save(account);

        return toResponse(account);
    }

    private String getUsername(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED);
        }

        return authentication.getName();
    }

    private ProfileResponse toResponse(UserAccount account) {

        return new ProfileResponse(
                account.getId(),
                account.getFullName(),
                account.getUsername(),
                account.getRole().name(),
                account.getRecoveryEmail(),
                account.isRecoveryEmailVerified()
        );
    }

    public record UpdateProfileRequest(
            @NotBlank
            @Size(max = 100)
            String fullName
    ) {}

    public record ProfileResponse(
            Long id,
            String fullName,
            String username,
            String role,
            String recoveryEmail,
            boolean recoveryEmailVerified
    ) {}
}
