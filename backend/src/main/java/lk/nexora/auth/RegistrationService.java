package lk.nexora.auth;

import java.util.UUID;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationService {

    private final ParentIdentityRepository parentIdentityRepository;
    private final ParentChildLinkRepository parentChildLinkRepository;
    private final ParentNicHasher parentNicHasher;
    private final AdminInvitationRepository invitationRepository;
    private final UserAccountRepository userRepository;
    private final InstructorApplicationRepository instructorApplicationRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(
            UserAccountRepository userRepository,
            AdminInvitationRepository invitationRepository,
            InstructorApplicationRepository instructorApplicationRepository,
            PasswordEncoder passwordEncoder,
            ParentIdentityRepository parentIdentityRepository,
            ParentChildLinkRepository parentChildLinkRepository,
            ParentNicHasher parentNicHasher) {

        this.userRepository = userRepository;
        this.invitationRepository = invitationRepository;
        this.instructorApplicationRepository =
                instructorApplicationRepository;
        this.passwordEncoder = passwordEncoder;

        this.parentIdentityRepository = parentIdentityRepository;
        this.parentChildLinkRepository = parentChildLinkRepository;
        this.parentNicHasher = parentNicHasher;
    }

    // Parent Registration

    @Transactional
    public Long registerParent(ParentRegistrationRequest request) {

        String nicHash = parentNicHasher.hash(request.nic());

        if (parentIdentityRepository.existsByNicHash(nicHash)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to create parent account"
            );
        }

        String internalUsername = "par-" + UUID.randomUUID();

        UserAccount account = createAccount(
                request.parentName(),
                internalUsername,
                request.password(),
                Role.PARENT
        );

        try {

            parentIdentityRepository.saveAndFlush(
                    new ParentIdentity(account, nicHash)
            );

        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to create parent account"
            );
        }

        return account.getId();
    }

    // Student Registration

    @Transactional
    public Long registerStudent(StudentRegistrationRequest request) {

        String username = request.username()
                .toLowerCase(Locale.ROOT);

        if (username.startsWith("adm-")
                || username.startsWith("ins-")
                || username.startsWith("par-")
                || parentNicHasher.looksLikeNic(username)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Choose a different username"
            );
        }

        String parentNicHash =
                parentNicHasher.hash(request.parentNic());

        UserAccount account = createAccount(
                request.studentName(),
                username,
                request.password(),
                Role.STUDENT
        );

        parentChildLinkRepository.save(
                new ParentChildLink(account, parentNicHash)
        );

        return account.getId();
    }

    // Legacy Admin Registration

    @Transactional
    public Long registerAdmin(AdminRegistrationRequest request) {

        if (request.password().codePointCount(
                0, request.password().length()) < 15) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid password length"
            );
        }

        String codeHash =
                InvitationCodeHasher.hash(request.invitationCode());

        AdminInvitation invitation = invitationRepository
                .findForUpdate(codeHash)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid or expired invitation"
                ));

        if (!invitation.isUsable(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid or expired invitation"
            );
        }

        UserAccount account = createAccount(
                request.fullName(),
                request.username(),
                request.password(),
                Role.ADMIN
        );

        invitation.consume(Instant.now());

        return account.getId();
    }

    // Legacy Instructor Registration

    @Transactional
    public Long registerInstructor(
            InstructorRegistrationRequest request) {

        if (request.password().codePointCount(
                0, request.password().length()) < 15) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid password length"
            );
        }

        UserAccount account = createAccount(
                request.fullName(),
                request.username(),
                request.password(),
                Role.INSTRUCTOR
        );

        InstructorApplication application =
                new InstructorApplication(
                        account,
                        request.specialization().strip()
                );

        instructorApplicationRepository.save(application);

        return account.getId();
    }

    // Common Account Creation

    private UserAccount createAccount(
            String fullName,
            String rawUsername,
            String password,
            Role role) {

        String username =
                rawUsername.toLowerCase(Locale.ROOT);

        if (userRepository.existsByUsername(username)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username unavailable"
            );
        }

        if (password.codePointCount(0, password.length()) < 8
                || password.getBytes(
                        StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid password length"
            );
        }

        String hashedPassword =
                passwordEncoder.encode(password);

        UserAccount account = new UserAccount(
                fullName.strip(),
                username,
                hashedPassword,
                role
        );

        try {

            return userRepository.saveAndFlush(account);

        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to create account"
            );
        }
    }
}