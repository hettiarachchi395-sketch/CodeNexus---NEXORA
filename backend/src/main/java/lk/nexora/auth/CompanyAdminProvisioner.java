
package lk.nexora.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class CompanyAdminProvisioner implements ApplicationRunner {

    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public CompanyAdminProvisioner(
            UserAccountRepository userRepository,
            PasswordEncoder passwordEncoder,
            Environment environment) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {

        boolean enabled = Boolean.parseBoolean(
                environment.getProperty(
                        "NEXORA_COMPANY_ADMIN_ENABLED", "false"));

        if (!enabled) {
            return;
        }

        String adminId = environment.getProperty(
                "NEXORA_COMPANY_ADMIN_ID", "").strip();

        String fullName = environment.getProperty(
                "NEXORA_COMPANY_ADMIN_NAME", "").strip();

        String password = environment.getProperty(
                "NEXORA_COMPANY_ADMIN_PASSWORD", "");

        if (!adminId.matches("(?i)ADM-[A-Z0-9]{8,24}")) {
            throw new IllegalStateException(
                    "Invalid company admin ID");
        }

        if (fullName.isBlank() || fullName.length() > 100
                || fullName.codePoints()
                    .anyMatch(Character::isISOControl)) {
            throw new IllegalStateException(
                    "Invalid admin full name");
        }

        if (password.codePointCount(0, password.length()) < 15
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    "Invalid admin password length");
        }

        String username = adminId.toLowerCase(Locale.ROOT);

        var existing = userRepository.findByUsername(username);

        if (existing.isPresent()) {

            if (existing.get().getRole() != Role.ADMIN) {
                throw new IllegalStateException(
                        "Company admin ID is unavailable");
            }

            System.out.println(
                    "Company admin account already exists.");
            return;
        }

        UserAccount account = new UserAccount(
                fullName,
                username,
                passwordEncoder.encode(password),
                Role.ADMIN
        );

        userRepository.saveAndFlush(account);

        System.out.println(
                "Company admin account provisioned successfully.");
    }
}
