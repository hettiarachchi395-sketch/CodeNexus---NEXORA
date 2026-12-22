package lk.nexora.assessment.user;

import lk.nexora.assessment.service.AssessmentException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Used outside demo mode until real login exists. It lets nobody in. */
@Component
@Profile("!demo")
public class NoLoginCurrentUserProvider implements CurrentUserProvider {

    @Override
    public CurrentUser get() {
        throw new AssessmentException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
    }
}
