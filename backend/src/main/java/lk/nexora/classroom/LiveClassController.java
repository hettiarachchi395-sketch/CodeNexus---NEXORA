package lk.nexora.classroom;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Every address asks who the user is first, so nobody unknown gets in. */
@RestController
@RequestMapping("/api/classroom")
public class LiveClassController {

    private final LiveClassService service;
    private final ClassroomUserProvider users;

    public LiveClassController(LiveClassService service, ClassroomUserProvider users) {
        this.service = service;
        this.users = users;
    }

    @GetMapping("/me")
    public ClassroomUser me() {
        return users.get();
    }

    @GetMapping("/classes")
    public List<LiveClassService.ClassView> schedule() {
        users.get();
        return service.schedule();
    }

    @GetMapping("/classes/{id}")
    public LiveClassService.ClassView one(@PathVariable Long id) {
        users.get();
        return service.one(id);
    }

    @PostMapping("/classes/{id}/join")
    public LiveClassService.Joined join(@PathVariable Long id) {
        return service.join(id, users.get());
    }

    @PostMapping("/classes/{id}/ping")
    public LiveClassService.Presence ping(@PathVariable Long id) {
        return service.ping(id, users.get());
    }

    @PostMapping("/classes/{id}/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@PathVariable Long id) {
        service.leave(id, users.get());
    }
}
