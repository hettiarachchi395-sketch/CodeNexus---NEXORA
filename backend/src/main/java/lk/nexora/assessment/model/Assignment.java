package lk.nexora.assessment.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "assessment_assignments")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 200)
    public String title;

    @Column(name = "course_id", nullable = false)
    public String courseId;

    @Column(name = "instructor_id", nullable = false, updatable = false, length = 100)
    public String instructorId;

    @Column(nullable = false, length = 5000)
    public String instructions = "";

    public Instant deadline;

    @Column(name = "needs_code", nullable = false)
    public boolean needsCode;

    @Column(name = "needs_explanation", nullable = false)
    public boolean needsExplanation;

    /** A photo or a video. */
    @Column(name = "needs_media", nullable = false)
    public boolean needsMedia;

    /** Only used when needsCode is true. */
    @Enumerated(EnumType.STRING)
    @Column(name = "code_language", length = 20)
    public CodeLanguage codeLanguage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public AssignmentStatus status = AssignmentStatus.DRAFT;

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
    @JoinColumn(name = "assignment_id", nullable = false)
    @OrderColumn(name = "sort_order")
    public List<AssignmentPart> parts = new ArrayList<>();

    protected Assignment() {
    }

    public Assignment(String instructorId) {
        this.instructorId = instructorId;
    }

    public int totalMarks() {
        return parts.stream().mapToInt(p -> p.marks == null ? 0 : p.marks).sum();
    }
}
