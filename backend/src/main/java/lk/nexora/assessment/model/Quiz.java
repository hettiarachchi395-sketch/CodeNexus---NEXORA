package lk.nexora.assessment.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "assessment_quizzes")
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 200)
    public String title;

    @Column(name = "course_id", nullable = false)
    public String courseId;

    @Column(name = "instructor_id", nullable = false, updatable = false, length = 100)
    public String instructorId;

    @Column(name = "time_limit_minutes")
    public Integer timeLimitMinutes;

    public Instant deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public QuizStatus status = QuizStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt = Instant.now();

    @Column(name = "published_at")
    public Instant publishedAt;

    /** Goes up on every save, so an old browser tab cannot overwrite newer work. */
    @Version
    @Column(nullable = false)
    public Long version;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "quiz_id", nullable = false)
    @OrderColumn(name = "sort_order")
    public List<Question> questions = new ArrayList<>();

    protected Quiz() {
    }

    public Quiz(String instructorId) {
        this.instructorId = instructorId;
    }

    public int totalMarks() {
        return questions.stream().mapToInt(q -> q.marks == null ? 0 : q.marks).sum();
    }
}
