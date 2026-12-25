package lk.nexora.classroom;

import jakarta.persistence.*;

import java.time.Instant;

/** One row for each student and each kind of work. */
@Entity
@Table(name = "classroom_saved_work",
        uniqueConstraints = @UniqueConstraint(name = "uq_classroom_work", columnNames = {"student_id", "kind"}))
public class SavedWork {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "student_id", nullable = false, updatable = false, length = 100)
    public String studentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 20)
    public WorkKind kind;

    /** The work as JSON text. */
    @Column(name = "content", nullable = false, columnDefinition = "text")
    public String content;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    protected SavedWork() {
    }

    public SavedWork(String studentId, WorkKind kind) {
        this.studentId = studentId;
        this.kind = kind;
    }
}
