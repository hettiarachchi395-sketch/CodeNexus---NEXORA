package lk.nexora.auth;

import java.util.Locale;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AccountDetailsService implements UserDetailsService {

    private final UserAccountRepository userRepository;
    private final InstructorApplicationRepository applicationRepository;

    public AccountDetailsService(
            UserAccountRepository userRepository,
            InstructorApplicationRepository applicationRepository) {

        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {

        UserAccount account = userRepository
                .findByUsername(username.toLowerCase(Locale.ROOT))
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        boolean disabled =
                account.getRole() == Role.INSTRUCTOR
                && !applicationRepository.existsByInstructor_IdAndStatus(
                    account.getId(),
                    InstructorApplication.Status.APPROVED
                );

        return User.withUsername(account.getUsername())
                .password(account.getPasswordHash())
                .roles(account.getRole().name())
                .disabled(disabled)
                .build();
    }
}