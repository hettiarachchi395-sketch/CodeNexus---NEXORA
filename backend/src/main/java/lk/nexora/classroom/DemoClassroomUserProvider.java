package lk.nexora.classroom;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * DEMO ONLY, NOT SECURITY. Anyone can send this header.
 * All demo users are listed here and nowhere else. The page asks for this list to
 * build its buttons, so outside demo mode there is no list and there are no buttons.
 */
@RestController
@Profile("demo")
public class DemoClassroomUserProvider implements ClassroomUserProvider {

    public static final String HEADER = "X-Demo-User";

    /** The key is what the browser sends in the header. */
    public record DemoUser(String key, String name, ClassroomRole role) {
    }

    private record Account(String key, ClassroomUser user) {
    }

    private static final List<Account> ACCOUNTS = List.of(
            new Account("instructor", new ClassroomUser("100", "Ms. Nethmi", ClassroomRole.INSTRUCTOR)),
            // Alex has the same ID as the saved code and circuit work.
            new Account("student", new ClassroomUser(DemoClassroomStudent.ID, "Alex Fernando", ClassroomRole.STUDENT)),
            new Account("student2", new ClassroomUser("student-demo-2", "Sara Perera", ClassroomRole.STUDENT)));

    private final HttpServletRequest request;

    public DemoClassroomUserProvider(HttpServletRequest request) {
        this.request = request;
    }

    @Override
    public ClassroomUser get() {
        String key = request.getHeader(HEADER);
        return ACCOUNTS.stream()
                .filter(account -> account.key().equals(key))
                .map(Account::user)
                .findFirst()
                .orElseThrow(() -> new ClassroomException(HttpStatus.UNAUTHORIZED, "Please choose a demo user first."));
    }

    @GetMapping("/api/classroom/demo-users")
    public List<DemoUser> demoUsers() {
        return ACCOUNTS.stream()
                .map(account -> new DemoUser(account.key(), account.user().name(), account.user().role()))
                .toList();
    }
}
