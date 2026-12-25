package lk.nexora.classroom;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** DEMO ONLY, NOT SECURITY. Everyone is the same demo student. */
@Component
@Profile("demo")
public class DemoClassroomStudent implements ClassroomStudent {

    /** The same ID that the course and hardware module uses before login. */
    public static final String ID = "student-demo-1";

    @Override
    public String id() {
        return ID;
    }
}
