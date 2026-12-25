package lk.nexora.classroom;

import org.springframework.http.HttpStatus;

/** An error with a message that is safe to show to the student. */
public class ClassroomException extends RuntimeException {

    public final HttpStatus status;

    public ClassroomException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
