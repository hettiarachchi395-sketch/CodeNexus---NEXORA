package lk.nexora.classroom;

import jakarta.persistence.*;

import java.time.Instant;

/** Attendance: one row for each time a student joins a class. */
@Entity
@Table(name = "classroom_visit",
        indexes = @Index(name = "ix_classroom_visit", columnList = "class_id, student_id"))
public class ClassVisit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "class_id", nullable = false, updatable = false)
    public Long classId;

    @Column(name = "student_id", nullable = false, updatable = false, length = 100)
    public String studentId;

    @Column(name = "student_name", nullable = false, length = 100)
    public String studentName;

    @Column(name = "joined_at", nullable = false, updatable = false)
    public Instant joinedAt;

    /** The last time the student's page said "still here". */
    @Column(name = "last_seen_at", nullable = false)
    public Instant lastSeenAt;

    /** Empty while the student is in the class. */
    @Column(name = "left_at")
    public Instant leftAt;

    protected ClassVisit() {
    }

    public ClassVisit(Long classId, ClassroomUser student, Instant now) {
        this.classId = classId;
        this.studentId = student.id();
        this.studentName = student.name();
        this.joinedAt = now;
        this.lastSeenAt = now;
    }
}
