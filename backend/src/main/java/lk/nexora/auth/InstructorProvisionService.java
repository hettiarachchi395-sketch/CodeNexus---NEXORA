
package lk.nexora.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InstructorProvisionService {

    private static final String ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final SecureRandom random = new SecureRandom();

    private final InstructorProvisionRepository provisionRepository;
    private final UserAccountRepository userRepository;
    private final InstructorApplicationRepository applicationRepository;
    private final PasswordEncoder passwordEncoder;

    public InstructorProvisionService(
            InstructorProvisionRepository provisionRepository,
            UserAccountRepository userRepository,
            InstructorApplicationRepository applicationRepository,
            PasswordEncoder passwordEncoder) {

        this.provisionRepository = provisionRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public IssuedInstructor issue(
            String rawName,
            String rawSubject,
            String adminUsername) {

        UserAccount admin = userRepository
                .findByUsername(adminUsername)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED));

        if (admin.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN);
        }

        String fullName = validateText(rawName, 100);
        String subject = validateText(rawSubject, 150);

        String registrationId;
        String normalizedId;
        String codeHash;

        do {
            registrationId = generateId();
            normalizedId = registrationId.toLowerCase(Locale.ROOT);
            codeHash = hashId(normalizedId);

        } while (
                provisionRepository.existsByRegistrationIdHash(codeHash)
                || userRepository.existsByUsername(normalizedId)
        );

        Instant now = Instant.now();

        InstructorProvision provision =
                new InstructorProvision(
                        fullName,
                        subject,
                        codeHash,
                        admin,
                        now,
                        now.plus(7, ChronoUnit.DAYS)
                );

        provisionRepository.saveAndFlush(provision);

        return new IssuedInstructor(
                provision.getId(),
                fullName,
                subject,
                registrationId,
                provision.getExpiresAt()
        );
    }

    @Transactional
    public Long activate(
            String registrationId,
            String password) {

        String username = registrationId
                .strip()
                .toLowerCase(Locale.ROOT);

        if (!username.matches(
                "ins-[abcdefghjklmnpqrstuvwxyz23456789]{20}")) {

            throw invalidId();
        }

        if (password.isBlank()
                || password.codePointCount(0, password.length()) < 15
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid password length");
        }

        InstructorProvision provision = provisionRepository
                .findForUpdate(hashId(username))
                .orElseThrow(() -> new ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "Invalid or unavailable instructor ID"
));

        Instant now = Instant.now();

        if (!provision.isUsable(now)
                || userRepository.existsByUsername(username)) {

            throw invalidId();
        }

        UserAccount account = new UserAccount(
                provision.getFullName(),
                username,
                passwordEncoder.encode(password),
                Role.INSTRUCTOR
        );

        userRepository.saveAndFlush(account);

        InstructorApplication application =
                new InstructorApplication(
                        account,
                        provision.getSubject()
                );

        application.approve(provision.getIssuedBy());

        applicationRepository.save(application);

        provision.activate(account, now);

        return account.getId();
    }

    @Transactional(readOnly = true)
    public List<InstructorSummary> list() {

        Instant now = Instant.now();

        return provisionRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(provision -> new InstructorSummary(
                        provision.getId(),
                        provision.getFullName(),
                        provision.getSubject(),
                        provision.getActivatedAt() != null
                                ? "ACTIVE"
                                : provision.isUsable(now)
                                    ? "UNACTIVATED"
                                    : "EXPIRED",
                        provision.getInstructor() == null
                                ? null
                                : provision.getInstructor().getUsername(),
                        provision.getExpiresAt()
                ))
                .toList();
    }

    private String generateId() {

        StringBuilder id = new StringBuilder("INS-");

        for (int i = 0; i < 20; i++) {
            id.append(ALPHABET.charAt(
                    random.nextInt(ALPHABET.length())));
        }

        return id.toString();
    }

    private String hashId(String id) {

        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(id.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String validateText(String value, int maxLength) {

        String text = value == null ? "" : value.strip();

        if (text.isBlank() || text.length() > maxLength
                || text.codePoints()
                    .anyMatch(Character::isISOControl)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid instructor details");
        }

        return text;
    }

    private ResponseStatusException invalidId() {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or unavailable instructor ID");
    }

    public record IssuedInstructor(
            Long id,
            String fullName,
            String subject,
            String registrationId,
            Instant expiresAt
    ) {}

    public record InstructorSummary(
            Long id,
            String fullName,
            String subject,
            String status,
            String username,
            Instant expiresAt
    ) {}
}
