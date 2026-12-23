package lk.nexora.assessment.api;

import lk.nexora.assessment.dto.*;
import lk.nexora.assessment.service.AttemptService;
import lk.nexora.assessment.service.QuizService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assessment/student/quizzes")
public class StudentQuizController {

    private final QuizService quizzes;
    private final AttemptService attempts;

    public StudentQuizController(QuizService quizzes, AttemptService attempts) {
        this.quizzes = quizzes;
        this.attempts = attempts;
    }

    @GetMapping
    public List<StudentQuizSummary> list() {
        return attempts.list();
    }

    @GetMapping("/{id}")
    public StudentQuizResponse get(@PathVariable Long id) {
        return quizzes.getForStudent(id);
    }

    @PostMapping("/{id}/attempt")
    public AttemptResponse start(@PathVariable Long id) {
        return attempts.start(id);
    }

    @GetMapping("/{id}/attempt")
    public AttemptResponse attempt(@PathVariable Long id) {
        return attempts.get(id);
    }

    @PutMapping("/{id}/attempt/answers/{questionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveAnswer(@PathVariable Long id, @PathVariable Long questionId, @RequestBody AnswerRequest request) {
        attempts.saveAnswer(id, questionId, request);
    }

    @PostMapping("/{id}/attempt/submit")
    public ResultResponse submit(@PathVariable Long id) {
        return attempts.submit(id);
    }
}
