package lk.nexora.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "student_parent_nic_links",
    indexes = {
        @Index(
            name = "idx_student_parent_nic_hash",
            columnList = "parent_nic_hash"
        )
    }
)
public class ParentChildLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "student_user_id",
        nullable = false,
        unique = true
    )
    private UserAccount student;

    @Column(
        name = "parent_nic_hash",
        nullable = false,
        length = 64
    )
    private String parentNicHash;

    @Column(nullable = false)
    private Instant createdAt;

    protected ParentChildLink() {
    }

    public ParentChildLink(
            UserAccount student,
            String parentNicHash) {

        this.student = student;
        this.parentNicHash = parentNicHash;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public UserAccount getStudent() {
        return student;
    }

    public String getParentNicHash() {
        return parentNicHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}