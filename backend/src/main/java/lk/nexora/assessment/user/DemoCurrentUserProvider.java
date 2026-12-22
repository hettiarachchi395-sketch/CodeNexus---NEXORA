package lk.nexora.assessment.user;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * DEMO ONLY, NOT SECURITY. Anyone can send this header.
 * "X-Demo-User: instructor" is the demo instructor. Anything else is the demo student.
 */
@Component
@Profile("demo")
public class DemoCurrentUserProvider implements CurrentUserProvider {

    public static final String HEADER = "X-Demo-User";
    public static final Long DEMO_INSTRUCTOR_ID = 100L;
    /** Alex Fernando in SeedData. */
    public static final Long DEMO_STUDENT_ID = 4L;

    private final HttpServletRequest request;

    public DemoCurrentUserProvider(HttpServletRequest request) {
        this.request = request;
    }

    @Override
    public CurrentUser get() {
        if ("instructor".equalsIgnoreCase(request.getHeader(HEADER))) {
            return new CurrentUser(DEMO_INSTRUCTOR_ID, Role.INSTRUCTOR);
        }
        return new CurrentUser(DEMO_STUDENT_ID, Role.STUDENT);
    }
}
