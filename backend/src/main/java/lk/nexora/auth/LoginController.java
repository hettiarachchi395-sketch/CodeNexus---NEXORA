package lk.nexora.auth;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.*;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class LoginController {

    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository userRepository;
    private final SecurityContextRepository contextRepository;
    private final SessionAuthenticationStrategy sessionStrategy;
    private final ParentIdentityRepository parentIdentityRepository;
    private final ParentNicHasher parentNicHasher;

    public LoginController(
            AuthenticationManager authenticationManager,
            UserAccountRepository userRepository,
            SecurityContextRepository contextRepository,
            SessionAuthenticationStrategy sessionStrategy,
            ParentIdentityRepository parentIdentityRepository,
            ParentNicHasher parentNicHasher) {

        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.contextRepository = contextRepository;
        this.sessionStrategy = sessionStrategy;
        this.parentIdentityRepository = parentIdentityRepository;
        this.parentNicHasher = parentNicHasher;
    }

    // CSRF Token

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {

        return Map.of(
                "headerName", token.getHeaderName(),
                "token", token.getToken()
        );
    }

    // Unified Login

    @PostMapping("/login")
    public SessionUser login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid credentials"
            );
        }

        String username = resolveUsername(request.username());

        Authentication authentication;

        try {

            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken
                            .unauthenticated(
                                    username,
                                    request.password()
                            )
            );

        } catch (AuthenticationException e) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid credentials"
            );
        }

        SessionUser user = getUser(authentication.getName());

        sessionStrategy.onAuthentication(
                authentication,
                httpRequest,
                httpResponse
        );

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        contextRepository.saveContext(
                context,
                httpRequest,
                httpResponse
        );

        return user;
    }

    // Resolve Parent NIC or Normal Username

    private String resolveUsername(String identifier) {

        String value = identifier.strip();

        if (parentNicHasher.looksLikeNic(value)) {

            String nicHash = parentNicHasher.hash(value);

            return parentIdentityRepository
                    .findUsernameByNicHash(nicHash)
                    .orElse(value);
        }

        return value;
    }

    // Current Authenticated Account

    @GetMapping("/me")
    public SessionUser me(Authentication authentication) {

        return getUser(authentication.getName());
    }

    private SessionUser getUser(String username) {

        UserAccount account = userRepository
                .findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid credentials"
                ));

        return new SessionUser(
                account.getId(),
                account.getFullName(),
                account.getUsername(),
                account.getRole().name()
        );
    }

    public record SessionUser(
            Long id,
            String name,
            String username,
            String role
    ) {}
}