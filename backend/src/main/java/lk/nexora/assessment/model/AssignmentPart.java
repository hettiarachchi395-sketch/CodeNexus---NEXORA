package lk.nexora.assessment.model;

import jakarta.persistence.*;

/** One marking part. Description and marks may be empty while the assignment is a draft. */
@Entity
@Table(name = "assessment_assignment_parts")
public class AssignmentPart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 200)
    public String name = "";

    @Column(nullable = false, length = 1000)
    public String description = "";

    public Integer marks;
}
