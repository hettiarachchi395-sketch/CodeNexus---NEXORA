package lk.nexora.assessment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "assessment_topics",
        uniqueConstraints = @UniqueConstraint(name = "uq_assessment_topic", columnNames = {"course_id", "name"}))
public class Topic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "course_id", nullable = false)
    public String courseId;

    @Column(nullable = false, length = 100)
    public String name;

    protected Topic() {
    }

    public Topic(String courseId, String name) {
        this.courseId = courseId;
        this.name = name;
    }
}
