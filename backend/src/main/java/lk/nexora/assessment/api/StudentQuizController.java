package lk.nexora.assessment.api;

import lk.nexora.assessment.dto.StudentQuizResponse;
import lk.nexora.assessment.service.QuizService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assessment/student")
public class StudentQuizController {

    private final QuizService service;

    public StudentQuizController(QuizService service) {
        this.service = service;
    }

    @GetMapping("/quizzes/{id}")
    public StudentQuizResponse get(@PathVariable Long id) {
        return service.getForStudent(id);
    }
}
