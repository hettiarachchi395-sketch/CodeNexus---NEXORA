package lk.nexora.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "admin_invitations")
public class AdminInvitation {

    @Id
    @Column(name = "code_hash", length = 64)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    protected AdminInvitation() {
    }

    public AdminInvitation(String codeHash, Instant expiresAt) {
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
    }

    public boolean isUsable(Instant now) {
        return usedAt == null && expiresAt.isAfter(now);
    }

    public void consume(Instant now) {
        this.usedAt = now;
    }
}