package lk.nexora.classroom;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Used outside demo mode until real login exists. It lets nobody in. */
@Component
@Profile("!demo")
public class NoLoginClassroomUserProvider implements ClassroomUserProvider {

    @Override
    public ClassroomUser get() {
        throw new ClassroomException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
    }
}
