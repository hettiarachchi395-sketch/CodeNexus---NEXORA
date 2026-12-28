package lk.nexora.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth/recovery")
public class AccountRecoveryController {

    private final AccountRecoveryService recovery;
    private final UserAccountRepository users;

    private final Map<String, RequestWindow> requestWindows =
            new HashMap<>();

    private long lastCleanup;

    public AccountRecoveryController(
            AccountRecoveryService recovery,
            UserAccountRepository users) {

        this.recovery = recovery;
        this.users = users;
    }

    @GetMapping("/email/status")
    public EmailStatus emailStatus(Authentication authentication) {

        UserAccount account = users
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED));

        return new EmailStatus(
                account.isRecoveryEmailVerified(),
                account.getRecoveryEmail()
        );
    }

    @PostMapping("/email/request")
    public Map<String, Object> requestEmail(
            @Valid @RequestBody EmailRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        checkRateLimit(httpRequest);

        UUID id = recovery.requestEmailVerification(
                authentication.getName(),
                request.email(),
                request.currentPassword()
        );

        return Map.of(
                "challengeId", id,
                "message", "Verification code requested"
        );
    }

    @PostMapping("/email/verify")
    public Map<String, String> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        checkRateLimit(httpRequest);

        boolean verified;

        try {
            verified = recovery.verifyEmail(
                    authentication.getName(),
                    request.challengeId(),
                    request.code()
            );

        } catch (DataIntegrityViolationException error) {
            verified = false;
        }

        if (!verified) {
            throw invalidCode();
        }

        return Map.of(
                "message", "Recovery email verified successfully"
        );
    }

    @PostMapping("/password/request")
    public Map<String, Object> requestPassword(
            @Valid @RequestBody PasswordRequest request,
            HttpServletRequest httpRequest) {

        checkRateLimit(httpRequest);

        UUID id = recovery.requestPasswordReset(
                request.identifier(),
                request.role()
        );

        return Map.of(
                "challengeId", id,
                "message",
                "If the account has a verified recovery email, "
                + "a verification code will be sent."
        );
    }

    @PostMapping("/password/reset")
    public Map<String, String> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest) {

        checkRateLimit(httpRequest);

        boolean reset = recovery.resetPassword(
                request.challengeId(),
                request.role(),
                request.code(),
                request.newPassword(),
                request.confirmPassword()
        );

        if (!reset) {
            throw invalidCode();
        }

        HttpSession session = httpRequest.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        SecurityContextHolder.clearContext();

        return Map.of(
                "message", "Password reset successfully"
        );
    }

    private ResponseStatusException invalidCode() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired verification code"
        );
    }

    private synchronized void checkRateLimit(
            HttpServletRequest request) {

        long now = Instant.now().getEpochSecond();

        if (now - lastCleanup >= 60) {
            requestWindows.entrySet().removeIf(
                entry -> entry.getValue().expiresAt() <= now
            );

            lastCleanup = now;
        }

        String address = request.getRemoteAddr();
        RequestWindow window = requestWindows.get(address);

        if (window == null || window.expiresAt() <= now) {

            if (window == null && requestWindows.size() >= 10000) {
                throw tooManyRequests();
            }

            requestWindows.put(
                address, new RequestWindow(1, now + 600)
            );

            return;
        }

        if (window.count() >= 30) {
            throw tooManyRequests();
        }

        requestWindows.put(
            address,
            new RequestWindow(
                window.count() + 1,
                window.expiresAt()
            )
        );
    }

    private ResponseStatusException tooManyRequests() {
        return new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Too many requests. Please try again later."
        );
    }

    private record RequestWindow(
            int count,
            long expiresAt
    ) {}

    public record EmailStatus(
            boolean verified,
            String email
    ) {}

    public record EmailRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String currentPassword
    ) {}

    public record VerifyEmailRequest(
            @NotNull UUID challengeId,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String code
    ) {}

    public record PasswordRequest(
            @NotBlank @Size(max = 254) String identifier,
            @NotNull Role role
    ) {}

    public record ResetPasswordRequest(
            @NotNull UUID challengeId,
            @NotNull Role role,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String code,
            @NotBlank @Size(max = 72) String newPassword,
            @NotBlank @Size(max = 72) String confirmPassword
    ) {}
}