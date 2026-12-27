package lk.nexora.classroom;

import jakarta.persistence.*;

import java.time.Instant;

/** One class on the schedule. */
@Entity
@Table(name = "classroom_class")
public class LiveClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "course_name", nullable = false, length = 100)
    public String courseName;

    @Column(name = "topic", nullable = false, length = 200)
    public String topic;

    @Column(name = "teacher_id", nullable = false, length = 100)
    public String teacherId;

    @Column(name = "teacher_name", nullable = false, length = 100)
    public String teacherName;

    @Column(name = "starts_at", nullable = false)
    public Instant startsAt;

    @Column(name = "length_minutes", nullable = false)
    public int lengthMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    public ClassStatus status;

    @Column(name = "started_at")
    public Instant startedAt;

    @Column(name = "ended_at")
    public Instant endedAt;

    /** Only sample classes have this, for example "robotics:2026-12-27". */
    @Column(name = "sample_key", unique = true, length = 60)
    public String sampleKey;
}
