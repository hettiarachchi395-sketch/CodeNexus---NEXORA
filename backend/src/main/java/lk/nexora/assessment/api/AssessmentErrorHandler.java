package lk.nexora.assessment.api;

import lk.nexora.assessment.service.AssessmentException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

/** Only handles errors from the assessment controllers. */
@RestControllerAdvice(basePackages = "lk.nexora.assessment")
public class AssessmentErrorHandler {

    @ExceptionHandler(AssessmentException.class)
    public ResponseEntity<Map<String, String>> expected(AssessmentException e) {
        return error(e.status, e.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, String>> changedElsewhere() {
        return error(HttpStatus.CONFLICT, "This quiz was changed somewhere else. Refresh the page and try again.");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, String>> unreadable() {
        return error(HttpStatus.BAD_REQUEST, "The request has missing or invalid data.");
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
