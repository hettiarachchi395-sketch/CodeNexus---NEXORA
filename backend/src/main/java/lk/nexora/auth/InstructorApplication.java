package lk.nexora.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "instructor_applications")
public class InstructorApplication {

    public enum Status {
        PENDING,
        APPROVED,
        REJECTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instructor_user_id",
                nullable = false, unique = true)
    private UserAccount instructor;

    @Column(nullable = false, length = 150)
    private String specialization;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_user_id")
    private UserAccount approvedBy;

    private Instant approvedAt;

    protected InstructorApplication() {
    }

    public InstructorApplication(
            UserAccount instructor, String specialization) {

        this.instructor = instructor;
        this.specialization = specialization;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getInstructor() {
        return instructor;
    }

    public String getSpecialization() {
        return specialization;
    }

    public Status getStatus() {
        return status;
    }

    public void approve(UserAccount admin) {
        this.status = Status.APPROVED;
        this.approvedBy = admin;
        this.approvedAt = Instant.now();
    }
}