package lk.nexora.assessment.api;

import lk.nexora.assessment.dto.*;
import lk.nexora.assessment.service.QuizService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assessment/instructor")
public class InstructorQuizController {

    private final QuizService service;

    public InstructorQuizController(QuizService service) {
        this.service = service;
    }

    @GetMapping("/courses")
    public List<CourseOption> courses() {
        return service.courseOptions();
    }

    @GetMapping("/quizzes")
    public List<QuizSummary> list() {
        return service.myQuizzes();
    }

    @PostMapping("/quizzes")
    @ResponseStatus(HttpStatus.CREATED)
    public InstructorQuizResponse create(@RequestBody QuizRequest request) {
        return service.create(request);
    }

    @GetMapping("/quizzes/{id}")
    public InstructorQuizResponse get(@PathVariable Long id) {
        return service.getMine(id);
    }

    @PutMapping("/quizzes/{id}")
    public InstructorQuizResponse update(@PathVariable Long id, @RequestBody QuizRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/quizzes/{id}/publish")
    public InstructorQuizResponse publish(@PathVariable Long id) {
        return service.publish(id);
    }
}
