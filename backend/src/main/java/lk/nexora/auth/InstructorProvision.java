
package lk.nexora.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "instructor_provisions")
public class InstructorProvision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 150)
    private String subject;

    @Column(nullable = false, unique = true, length = 64)
    private String registrationIdHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issued_by_user_id", nullable = false)
    private UserAccount issuedBy;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instructor_user_id", unique = true)
    private UserAccount instructor;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant activatedAt;

    protected InstructorProvision() {
    }

    public InstructorProvision(
            String fullName,
            String subject,
            String registrationIdHash,
            UserAccount issuedBy,
            Instant createdAt,
            Instant expiresAt) {

        this.fullName = fullName;
        this.subject = subject;
        this.registrationIdHash = registrationIdHash;
        this.issuedBy = issuedBy;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getSubject() {
        return subject;
    }

    public UserAccount getIssuedBy() {
        return issuedBy;
    }

    public UserAccount getInstructor() {
        return instructor;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getActivatedAt() {
        return activatedAt;
    }

    public boolean isUsable(Instant now) {
        return instructor == null
                && activatedAt == null
                && expiresAt.isAfter(now);
    }

    public void activate(
            UserAccount instructor, Instant now) {

        this.instructor = instructor;
        this.activatedAt = now;
    }
}
