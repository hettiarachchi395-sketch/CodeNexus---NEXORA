package lk.nexora.assessment.model;

import jakarta.persistence.*;

import java.time.Instant;

/** One student's work for one assignment. The file itself is in SubmissionMedia. */
@Entity
@Table(name = "assessment_submissions",
        uniqueConstraints = @UniqueConstraint(name = "uq_assessment_submission",
                columnNames = {"assignment_id", "student_id"}))
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "assignment_id", nullable = false, updatable = false)
    public Long assignmentId;

    @Column(name = "student_id", nullable = false, updatable = false, length = 100)
    public String studentId;

    @Column(nullable = false, length = 20000)
    public String code = "";

    @Column(nullable = false, length = 5000)
    public String explanation = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public SubmissionStatus status = SubmissionStatus.DRAFT;

    /** These three are empty when there is no file. The type is the one the server detected. */
    @Column(name = "media_name", length = 200)
    public String mediaName;

    @Column(name = "media_type", length = 50)
    public String mediaType;

    @Column(name = "media_size")
    public Long mediaSize;

    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt = Instant.now();

    /** The last time the student pressed Submit. */
    @Column(name = "submitted_at")
    public Instant submittedAt;

    protected Submission() {
    }

    public Submission(Long assignmentId, String studentId) {
        this.assignmentId = assignmentId;
        this.studentId = studentId;
    }
}
