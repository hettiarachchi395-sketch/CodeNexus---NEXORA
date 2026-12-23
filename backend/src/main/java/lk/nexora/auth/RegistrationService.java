package lk.nexora.auth;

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

    private final UserAccountRepository userRepository;
    private final ParentLinkRequestRepository linkRepository;
    private final StudentParentLinkRequestRepository studentLinkRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(
            UserAccountRepository userRepository,
            ParentLinkRequestRepository linkRepository,
            StudentParentLinkRequestRepository studentLinkRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.linkRepository = linkRepository;
        this.studentLinkRepository = studentLinkRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Long registerParent(ParentRegistrationRequest request) {

        UserAccount account = createAccount(
                request.parentName(),
                request.username(),
                request.password(),
                Role.PARENT
        );

        linkRepository.save(
                new ParentLinkRequest(
                        account,
                        request.childName().strip()
                )
        );

        return account.getId();
    }

    @Transactional
    public Long registerStudent(StudentRegistrationRequest request) {

        UserAccount account = createAccount(
                request.studentName(),
                request.username(),
                request.password(),
                Role.STUDENT
        );

        studentLinkRepository.save(
                new StudentParentLinkRequest(
                        account,
                        request.parentName().strip()
                )
        );

        return account.getId();
    }

    private UserAccount createAccount(
            String fullName,
            String rawUsername,
            String password,
            Role role) {

        String username = rawUsername.toLowerCase(Locale.ROOT);

        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username unavailable"
            );
        }

        if (password.codePointCount(0, password.length()) < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid password length"
            );
        }

        String hashedPassword = passwordEncoder.encode(password);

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