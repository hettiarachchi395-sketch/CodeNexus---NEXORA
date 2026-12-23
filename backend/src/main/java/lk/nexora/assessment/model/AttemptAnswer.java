package lk.nexora.assessment.model;

import jakarta.persistence.*;

/** What the student chose for one question. Saved while the quiz is running. */
@Entity
@Table(name = "assessment_attempt_answers",
        uniqueConstraints = @UniqueConstraint(name = "uq_assessment_answer", columnNames = {"attempt_id", "question_id"}))
public class AttemptAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "question_id", nullable = false, updatable = false)
    public Long questionId;

    /** 0 to 3, or empty when not answered. */
    @Column(name = "selected_option")
    public Integer selectedOption;

    @Column(name = "marked_for_review", nullable = false)
    public boolean markedForReview;

    protected AttemptAnswer() {
    }

    public AttemptAnswer(Long questionId) {
        this.questionId = questionId;
    }
}
