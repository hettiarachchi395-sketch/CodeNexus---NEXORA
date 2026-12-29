package lk.nexora.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "user_accounts")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "recovery_email", unique = true, length = 254)
    private String recoveryEmail;

    @Column(name = "recovery_email_verified_at")
    private Instant recoveryEmailVerifiedAt;

    @Column(name = "credential_version")
    private Long credentialVersion;

    protected UserAccount() {
    }

    public UserAccount(String fullName, String username,
                       String passwordHash, Role role) {
        this.fullName = fullName;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }
void updateFullName(String fullName) {
    this.fullName = fullName;
}
    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public String getRecoveryEmail() {
        return recoveryEmail;
    }

    public boolean isRecoveryEmailVerified() {
        return recoveryEmail != null
                && recoveryEmailVerifiedAt != null;
    }

    void setVerifiedRecoveryEmail(String email, Instant verifiedAt) {
        this.recoveryEmail = email;
        this.recoveryEmailVerifiedAt = verifiedAt;
    }

    public long getCredentialVersion() {
        return credentialVersion == null ? 0L : credentialVersion;
    }

    void changePasswordHash(String encodedPassword) {
        this.passwordHash = encodedPassword;
        this.credentialVersion = getCredentialVersion() + 1;
    }
}