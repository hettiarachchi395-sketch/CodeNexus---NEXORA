package lk.nexora.classroom;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class LiveClassService {

    /**
     * A page that says nothing for this long has gone. It is much longer than the 2 seconds
     * between pings, because browsers slow down the timers of hidden tabs.
     */
    static final Duration SILENT_LIMIT = Duration.ofMinutes(2);

    public record ClassView(Long id, String courseName, String topic, String teacherName, ClassStatus status,
                            Instant startsAt, Instant startedAt, int lengthMinutes, long studentCount) {
    }

    /** joined is false when this student is no longer in the class. */
    public record Presence(boolean joined, long studentCount) {
    }

    public record Joined(Instant joinedAt, long studentCount) {
    }

    private final LiveClassRepo classes;
    private final ClassVisitRepo visits;

    public LiveClassService(LiveClassRepo classes, ClassVisitRepo visits) {
        this.classes = classes;
        this.visits = visits;
    }

    /** Live and coming classes, earliest first. */
    @Transactional(readOnly = true)
    public List<ClassView> schedule() {
        return classes.findByStatusInOrderByStartsAt(List.of(ClassStatus.LIVE, ClassStatus.SCHEDULED))
                .stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public ClassView one(Long classId) {
        return view(classes.findById(classId).orElseThrow(LiveClassService::notFound));
    }

    /** Saves the join time. Joining again while still in the class changes nothing. */
    @Transactional
    public Joined join(Long classId, ClassroomUser user) {
        studentsOnly(user);
        LiveClass liveClass = classes.lockById(classId).orElseThrow(LiveClassService::notFound);
        if (liveClass.status != ClassStatus.LIVE) {
            throw new ClassroomException(HttpStatus.CONFLICT, "This class is not live.");
        }
        Instant now = Instant.now();
        ClassVisit visit = openVisit(classId, user)
                .filter(open -> !closeIfSilent(open, now))
                .orElseGet(() -> visits.save(new ClassVisit(classId, user, now)));
        visit.lastSeenAt = now;
        visits.flush();
        return new Joined(visit.joinedAt, count(classId));
    }

    /** "I am still here." */
    @Transactional
    public Presence ping(Long classId, ClassroomUser user) {
        studentsOnly(user);
        LiveClass liveClass = classes.lockById(classId).orElseThrow(LiveClassService::notFound);
        Instant now = Instant.now();
        ClassVisit visit = openVisit(classId, user).orElse(null);
        if (visit == null || liveClass.status != ClassStatus.LIVE) {
            return new Presence(false, count(classId));
        }
        if (closeIfSilent(visit, now)) {
            // The computer slept, for example. The gap is not counted as time in class.
            visit = visits.save(new ClassVisit(classId, user, now));
        }
        visit.lastSeenAt = now;
        visits.flush();
        return new Presence(true, count(classId));
    }

    /** Saves the leave time. Leaving twice is fine. */
    @Transactional
    public void leave(Long classId, ClassroomUser user) {
        studentsOnly(user);
        classes.lockById(classId).orElseThrow(LiveClassService::notFound);
        Instant now = Instant.now();
        openVisit(classId, user)
                .filter(visit -> !closeIfSilent(visit, now))
                .ifPresent(visit -> visit.leftAt = now);
    }

    /** Saves a leave time for pages that closed without saying so. */
    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void closeSilentVisits() {
        visits.closeSilent(Instant.now().minus(SILENT_LIMIT));
    }

    private java.util.Optional<ClassVisit> openVisit(Long classId, ClassroomUser user) {
        return visits.findByClassIdAndStudentIdAndLeftAtIsNull(classId, user.id());
    }

    private boolean closeIfSilent(ClassVisit visit, Instant now) {
        if (visit.lastSeenAt.isAfter(now.minus(SILENT_LIMIT))) {
            return false;
        }
        visit.leftAt = visit.lastSeenAt;
        return true;
    }

    private long count(Long classId) {
        return visits.countByClassIdAndLeftAtIsNullAndLastSeenAtAfter(classId, Instant.now().minus(SILENT_LIMIT));
    }

    private ClassView view(LiveClass c) {
        return new ClassView(c.id, c.courseName, c.topic, c.teacherName, c.status,
                c.startsAt, c.startedAt, c.lengthMinutes, count(c.id));
    }

    private static void studentsOnly(ClassroomUser user) {
        if (user.role() != ClassroomRole.STUDENT) {
            throw new ClassroomException(HttpStatus.FORBIDDEN, "Only students join a class this way.");
        }
    }

    private static ClassroomException notFound() {
        return new ClassroomException(HttpStatus.NOT_FOUND, "This class was not found.");
    }
}
