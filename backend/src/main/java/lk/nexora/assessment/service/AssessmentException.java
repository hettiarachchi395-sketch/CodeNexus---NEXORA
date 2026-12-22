package lk.nexora.assessment.service;

import org.springframework.http.HttpStatus;

/** An expected problem, with a message that is safe to show to the user. */
public class AssessmentException extends RuntimeException {

    public final HttpStatus status;

    public AssessmentException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
