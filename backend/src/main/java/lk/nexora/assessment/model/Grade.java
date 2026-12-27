package lk.nexora.assessment.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * The marks and feedback for one submission. It remembers which version of the work was graded: when the
 * student submits again, the grade is outdated until the instructor saves it for the new work.
 */
@Entity
@Table(name = "assessment_grades",
        uniqueConstraints = @UniqueConstraint(name = "uq_assessment_grade", columnNames = "submission_id"))
public class Grade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "submission_id", nullable = false, updatable = false)
    public Long submissionId;

    @Column(name = "instructor_id", nullable = false, updatable = false, length = 100)
    public String instructorId;

    /** The submission's submittedAt when it was graded. */
    @Column(name = "work_submitted_at", nullable = false)
    public Instant workSubmittedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public GradeStatus status = GradeStatus.DRAFT;

    @Column(nullable = false, length = 5000)
    public String feedback = "";

    /** Marking part id to marks. A draft may leave parts out. The total is always added up, never stored. */
    @ElementCollection
    @CollectionTable(name = "assessment_grade_marks",
            joinColumns = @JoinColumn(name = "grade_id", nullable = false))
    @MapKeyColumn(name = "part_id")
    @Column(name = "marks", nullable = false)
    public Map<Long, Integer> marks = new HashMap<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt = Instant.now();

    @Column(name = "published_at")
    public Instant publishedAt;

    @Version
    @Column(nullable = false)
    public Long version;

    protected Grade() {
    }

    public Grade(Long submissionId, String instructorId) {
        this.submissionId = submissionId;
        this.instructorId = instructorId;
    }

    public boolean isFor(Submission submission) {
        return workSubmittedAt.equals(submission.submittedAt);
    }

    /** True only when the student may see this grade. */
    public boolean isVisibleFor(Submission submission) {
        return status == GradeStatus.PUBLISHED && isFor(submission);
    }

    public int total() {
        return marks.values().stream().mapToInt(Integer::intValue).sum();
    }
}
