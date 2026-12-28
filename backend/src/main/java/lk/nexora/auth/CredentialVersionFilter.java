package lk.nexora.auth;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class CredentialVersionFilter
        extends OncePerRequestFilter {

    private final UserAccountRepository users;

    public CredentialVersionFilter(
            UserAccountRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()) {

            boolean valid = false;

            if (authentication.getPrincipal()
                    instanceof AccountPrincipal principal) {

                valid = users
                    .findByUsername(principal.getUsername())
                    .map(account ->
                        account.getCredentialVersion()
                            == principal.getCredentialVersion()
                        && authentication.getAuthorities()
                            .stream()
                            .anyMatch(authority ->
                                authority.getAuthority().equals(
                                    "ROLE_" + account.getRole().name()
                                )
                            )
                    )
                    .orElse(false);
            }

            if (!valid) {

                HttpSession session = request.getSession(false);

                if (session != null) {
                    try {
                        session.invalidate();
                    } catch (IllegalStateException ignored) {
                        // Session already invalidated.
                    }
                }

                SecurityContextHolder.clearContext();
            }
        }

        chain.doFilter(request, response);
    }
}