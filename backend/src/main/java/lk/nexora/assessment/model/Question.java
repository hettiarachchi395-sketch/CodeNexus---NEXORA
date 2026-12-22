package lk.nexora.assessment.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

/** Topic, marks and correctOption may be empty while the quiz is a draft. */
@Entity
@Table(name = "assessment_questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "question_text", nullable = false, length = 2000)
    public String text = "";

    @ManyToOne
    @JoinColumn(name = "topic_id")
    public Topic topic;

    public Integer marks;

    /** Position of the correct answer, 0 to 3. Never send this to students. */
    @Column(name = "correct_option")
    public Integer correctOption;

    @ElementCollection
    @CollectionTable(name = "assessment_options", joinColumns = @JoinColumn(name = "question_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "option_text", nullable = false, length = 500)
    public List<String> options = new ArrayList<>();
}
