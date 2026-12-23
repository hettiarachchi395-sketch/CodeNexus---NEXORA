package lk.nexora.assessment.api;

import lk.nexora.assessment.dto.TopicScoresResponse;
import lk.nexora.assessment.service.AttemptService;
import org.springframework.web.bind.annotation.*;

/** Extra data for the student's Assessments dashboard. The quiz list is in StudentQuizController. */
@RestController
@RequestMapping("/api/assessment/student")
public class StudentDashboardController {

    private final AttemptService attempts;

    public StudentDashboardController(AttemptService attempts) {
        this.attempts = attempts;
    }

    @GetMapping("/topic-scores")
    public TopicScoresResponse topicScores() {
        return attempts.topicScores();
    }
}
