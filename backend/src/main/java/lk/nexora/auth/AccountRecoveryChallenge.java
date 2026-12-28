package lk.nexora.auth;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "account_recovery_challenges",
    indexes = @Index(
        name = "idx_recovery_account_purpose",
        columnList = "account_id,purpose,created_at"
    )
)
public class AccountRecoveryChallenge {

    public enum Purpose {
        EMAIL_VERIFICATION,
        PASSWORD_RESET
    }

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private UserAccount account;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Purpose purpose;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "code_hash", nullable = false, length = 64)
    private String codeHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "remaining_attempts", nullable = false)
    private int remainingAttempts;

    @Column(name = "credential_version", nullable = false)
    private long credentialVersion;

    protected AccountRecoveryChallenge() {
    }

    public AccountRecoveryChallenge(
            UUID id,
            UserAccount account,
            Purpose purpose,
            String email,
            String codeHash,
            Instant createdAt,
            Instant expiresAt) {

        this.id = id;
        this.account = account;
        this.purpose = purpose;
        this.email = email;
        this.codeHash = codeHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.remainingAttempts = 3;
        this.credentialVersion = account.getCredentialVersion();
    }

    public UUID getId() {
        return id;
    }

    public UserAccount getAccount() {
        return account;
    }

    public Purpose getPurpose() {
        return purpose;
    }

    public String getEmail() {
        return email;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public long getCredentialVersion() {
        return credentialVersion;
    }

    public boolean isUsable(Instant now) {
        return usedAt == null
                && remainingAttempts > 0
                && expiresAt.isAfter(now);
    }

    public void recordFailedAttempt() {
        if (remainingAttempts > 0) {
            remainingAttempts--;
        }
    }

    public void consume(Instant now) {
        this.usedAt = now;
    }
}