package lk.nexora.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static lk.nexora.auth.AccountRecoveryChallenge.Purpose.*;

@Service
public class AccountRecoveryService {

    private final UserAccountRepository users;
    private final AccountRecoveryChallengeRepository challenges;
    private final RecoveryCodeGenerator codes;
    private final RecoveryMailService mail;
    private final PasswordEncoder passwords;
    private final ApplicationEventPublisher events;

    public AccountRecoveryService(
            UserAccountRepository users,
            AccountRecoveryChallengeRepository challenges,
            RecoveryCodeGenerator codes,
            RecoveryMailService mail,
            PasswordEncoder passwords,
            ApplicationEventPublisher events) {

        this.users = users;
        this.challenges = challenges;
        this.codes = codes;
        this.mail = mail;
        this.passwords = passwords;
        this.events = events;
    }

    @Transactional
    public UUID requestEmailVerification(
            String username,
            String email,
            String currentPassword) {

        requireConfiguration();

        UserAccount account = users
                .findByUsernameForUpdate(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED));

        if (currentPassword.getBytes(StandardCharsets.UTF_8).length > 72
                || !passwords.matches(
                    currentPassword, account.getPasswordHash())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid password"
            );
        }

        if (account.isRecoveryEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Recovery email already configured"
            );
        }

        return issueChallenge(
                account,
                EMAIL_VERIFICATION,
                normalize(email),
                true
        );
    }

    @Transactional
    public boolean verifyEmail(
            String username,
            UUID challengeId,
            String code) {

        UserAccount account = users
                .findByUsernameForUpdate(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED));

        AccountRecoveryChallenge challenge = challenges
                .findForUpdate(challengeId)
                .orElse(null);

        Instant now = Instant.now();

        if (account.isRecoveryEmailVerified()
                || !validChallenge(
                    challenge, account, EMAIL_VERIFICATION, now)) {
            return false;
        }

        if (!codes.matches(
                challengeId, code, challenge.getCodeHash())) {

            challenge.recordFailedAttempt();
            return false;
        }

        if (users.existsByRecoveryEmail(challenge.getEmail())) {
            challenge.consume(now);
            return false;
        }

        account.setVerifiedRecoveryEmail(
                challenge.getEmail(), now
        );

        challenge.consume(now);

        users.saveAndFlush(account);

        return true;
    }

    @Transactional
    public UUID requestPasswordReset(
            String identifier,
            Role role) {

        requireConfiguration();

        String value = normalize(identifier);

        Optional<UserAccount> result = value.contains("@")
                ? users.findByRecoveryEmailForUpdate(value)
                : users.findByUsernameForUpdate(value);

        if (result.isEmpty()) {
            return UUID.randomUUID();
        }

        UserAccount account = result.get();

        if (account.getRole() != role
                || !account.isRecoveryEmailVerified()) {
            return UUID.randomUUID();
        }

        return issueChallenge(
                account,
                PASSWORD_RESET,
                account.getRecoveryEmail(),
                false
        );
    }

    @Transactional
    public boolean resetPassword(
            UUID challengeId,
            Role role,
            String code,
            String newPassword,
            String confirmPassword) {

        validatePassword(
                role, newPassword, confirmPassword
        );

        Optional<String> username = challenges
                .findAccountUsernameById(challengeId);

        if (username.isEmpty()) {
            return false;
        }

        UserAccount account = users
                .findByUsernameForUpdate(username.get())
                .orElse(null);

        if (account == null || account.getRole() != role) {
            return false;
        }

        AccountRecoveryChallenge challenge = challenges
                .findForUpdate(challengeId)
                .orElse(null);

        Instant now = Instant.now();

        if (!validChallenge(
                challenge, account, PASSWORD_RESET, now)
                || !account.isRecoveryEmailVerified()
                || !account.getRecoveryEmail().equals(
                    challenge.getEmail())) {

            return false;
        }

        if (!codes.matches(
                challengeId, code, challenge.getCodeHash())) {

            challenge.recordFailedAttempt();
            return false;
        }

        account.changePasswordHash(
                passwords.encode(newPassword)
        );

        challenge.consume(now);

        events.publishEvent(
                new RecoveryMailService.RecoveryMail(
                    account.getRecoveryEmail(),
                    "NEXORA password updated",
                    "Your NEXORA password has been reset. "
                    + "If you did not request this change, "
                    + "contact support immediately."
                )
        );

        return true;
    }

    private UUID issueChallenge(
            UserAccount account,
            AccountRecoveryChallenge.Purpose purpose,
            String email,
            boolean showRateLimit) {

        Instant now = Instant.now();
        UUID id = UUID.randomUUID();

        Optional<AccountRecoveryChallenge> previous =
                challenges
                    .findTopByAccount_IdAndPurposeOrderByCreatedAtDesc(
                        account.getId(), purpose
                    );

        boolean tooSoon = previous
                .map(c -> c.getCreatedAt()
                        .isAfter(now.minusSeconds(60)))
                .orElse(false);

        long recentRequests = challenges
                .countByAccount_IdAndPurposeAndCreatedAtAfter(
                    account.getId(),
                    purpose,
                    now.minusSeconds(3600)
                );

        if (tooSoon || recentRequests >= 3) {

            if (showRateLimit) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait before requesting another code"
                );
            }

            return id;
        }

        previous.ifPresent(c -> {
            if (c.isUsable(now)) {
                c.consume(now);
            }
        });

        String code = codes.generate();

        challenges.save(
                new AccountRecoveryChallenge(
                    id,
                    account,
                    purpose,
                    email,
                    codes.hash(id, code),
                    now,
                    now.plusSeconds(600)
                )
        );

        events.publishEvent(
                new RecoveryMailService.RecoveryMail(
                    email,
                    "NEXORA verification code",
                    "Your verification code is: " + code
                    + "\n\nIt expires in 10 minutes."
                    + "\nDo not share this code."
                )
        );

        return id;
    }

    private boolean validChallenge(
            AccountRecoveryChallenge challenge,
            UserAccount account,
            AccountRecoveryChallenge.Purpose purpose,
            Instant now) {

        return challenge != null
                && challenge.getAccount().getId()
                    .equals(account.getId())
                && challenge.getPurpose() == purpose
                && challenge.getCredentialVersion()
                    == account.getCredentialVersion()
                && challenge.isUsable(now);
    }

    private void validatePassword(
            Role role,
            String password,
            String confirmPassword) {

        int minimum = role == Role.ADMIN
                || role == Role.INSTRUCTOR ? 15 : 8;

        if (!password.equals(confirmPassword)
                || password.codePointCount(
                    0, password.length()) < minimum
                || password.getBytes(
                    StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid password or passwords do not match"
            );
        }
    }

    private void requireConfiguration() {

        if (!codes.isConfigured() || !mail.isConfigured()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Account recovery is not configured"
            );
        }
    }

    private String normalize(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }
}