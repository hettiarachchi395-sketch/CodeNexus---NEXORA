package lk.nexora.assessment.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** One student's only attempt at one quiz. All times are set by the server. */
@Entity
@Table(name = "assessment_attempts",
        uniqueConstraints = @UniqueConstraint(name = "uq_assessment_attempt", columnNames = {"quiz_id", "student_id"}))
public class Attempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "quiz_id", nullable = false, updatable = false)
    public Long quizId;

    @Column(name = "student_id", nullable = false, updatable = false, length = 100)
    public String studentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public AttemptStatus status = AttemptStatus.IN_PROGRESS;

    @Column(name = "started_at", nullable = false)
    public Instant startedAt;

    /** The end of the time limit or the quiz deadline, whichever comes first. */
    @Column(name = "expires_at", nullable = false)
    public Instant expiresAt;

    @Column(name = "submitted_at")
    public Instant submittedAt;

    @Column(name = "earned_marks")
    public Integer earnedMarks;

    @Column(name = "correct_count")
    public Integer correctCount;

    @Column(name = "xp_awarded")
    public Integer xpAwarded;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "attempt_id", nullable = false)
    public List<AttemptAnswer> answers = new ArrayList<>();

    protected Attempt() {
    }

    public Attempt(Long quizId, String studentId, Instant startedAt, Instant expiresAt) {
        this.quizId = quizId;
        this.studentId = studentId;
        this.startedAt = startedAt;
        this.expiresAt = expiresAt;
    }
}
