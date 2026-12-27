package lk.nexora.classroom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
// An in-memory database, so tests do not need PostgreSQL.
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:liveclass;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class LiveClassApiTest {

    private static final String BASE = "/api/classroom";
    private static final String ALEX = "student";
    private static final String SARA = "student2";
    private static final String TEACHER = "instructor";

    @Autowired
    MockMvc mvc;
    @Autowired
    LiveClassRepo classes;
    @Autowired
    ClassVisitRepo visits;
    @Autowired
    LiveClassService service;
    @Autowired
    DemoClassSchedule schedule;

    private Long live;

    @BeforeEach
    void freshSchedule() {
        visits.deleteAll();
        classes.deleteAll();
        schedule.refresh(Instant.now());
        live = liveClass().id;
    }

    @Test
    void theScheduleHasOneLiveClassTodayAndThreeComing() throws Exception {
        as(ALEX, "/classes").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].status").value("LIVE"))
                .andExpect(jsonPath("$[0].courseName").value("Robotics Lab"))
                .andExpect(jsonPath("$[1].status").value("SCHEDULED"));
    }

    @Test
    void demoUsersHaveTheRightIdsAndRoles() throws Exception {
        as(ALEX, "/me").andExpect(jsonPath("$.id").value("student-demo-1"))
                .andExpect(jsonPath("$.role").value("STUDENT"));
        as(SARA, "/me").andExpect(jsonPath("$.id").value("student-demo-2"));
        as(TEACHER, "/me").andExpect(jsonPath("$.role").value("INSTRUCTOR"));
        mvc.perform(get(BASE + "/demo-users")).andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void nobodyGetsInWithoutAKnownDemoUser() throws Exception {
        mvc.perform(get(BASE + "/classes")).andExpect(status().isUnauthorized());
        as("admin", "/classes").andExpect(status().isUnauthorized());
        mvc.perform(post(BASE + "/classes/" + live + "/join")).andExpect(status().isUnauthorized());
        assertEquals(0, visits.count());
    }

    @Test
    void joiningAndLeavingSavesBothTimes() throws Exception {
        send(ALEX, live, "join").andExpect(status().isOk()).andExpect(jsonPath("$.studentCount").value(1));
        send(SARA, live, "join").andExpect(jsonPath("$.studentCount").value(2));
        send(ALEX, live, "leave").andExpect(status().isNoContent());
        send(SARA, live, "ping").andExpect(jsonPath("$.joined").value(true))
                .andExpect(jsonPath("$.studentCount").value(1));

        ClassVisit alex = visitsOf("student-demo-1").get(0);
        assertNotNull(alex.joinedAt);
        assertNotNull(alex.leftAt);
        assertNull(visitsOf("student-demo-2").get(0).leftAt);
    }

    @Test
    void joiningTwiceMakesOneRowAndRejoiningMakesAnother() throws Exception {
        send(ALEX, live, "join");
        send(ALEX, live, "join").andExpect(jsonPath("$.studentCount").value(1));
        assertEquals(1, visits.count());

        send(ALEX, live, "leave");
        send(ALEX, live, "leave").andExpect(status().isNoContent());
        send(ALEX, live, "ping").andExpect(jsonPath("$.joined").value(false));
        assertEquals(1, visits.count());

        send(ALEX, live, "join");
        assertEquals(2, visits.count());
    }

    @Test
    void aSilentStudentLeftWhenLastSeen() throws Exception {
        send(ALEX, live, "join");
        Instant lastSeen = goSilent();
        as(SARA, "/classes/" + live).andExpect(jsonPath("$.studentCount").value(0));

        service.closeSilentVisits();

        assertEquals(lastSeen, visitsOf("student-demo-1").get(0).leftAt);
    }

    @Test
    void aPingAfterALongGapStartsANewVisit() throws Exception {
        send(ALEX, live, "join");
        Instant lastSeen = goSilent();

        send(ALEX, live, "ping").andExpect(jsonPath("$.joined").value(true));

        assertEquals(2, visits.count());
        assertEquals(lastSeen, visitsOf("student-demo-1").get(0).leftAt);
    }

    @Test
    void onlyLiveClassesCanBeJoined() throws Exception {
        Long coming = classes.findBySampleKey("python").orElseThrow().id;
        send(ALEX, coming, "join").andExpect(status().isConflict());
        send(ALEX, 999_999L, "join").andExpect(status().isNotFound());
        assertEquals(0, visits.count());
    }

    @Test
    void theTeacherIsNotCountedAsAStudent() throws Exception {
        send(TEACHER, live, "join").andExpect(status().isForbidden());
        send(TEACHER, live, "ping").andExpect(status().isForbidden());
        send(TEACHER, live, "leave").andExpect(status().isForbidden());
        assertEquals(0, visits.count());
    }

    @Test
    void anotherDayGetsNewDatesAndKeepsAttendance() throws Exception {
        send(ALEX, live, "join");
        send(ALEX, live, "leave");
        Instant later = Instant.now().plus(Duration.ofDays(5));

        schedule.refresh(later);
        schedule.refresh(later);

        assertEquals(1, visits.findByClassIdOrderByJoinedAt(live).size());
        assertEquals(ClassStatus.ENDED, classes.findById(live).orElseThrow().status);
        LocalDate day = LocalDate.ofInstant(later, DemoClassSchedule.ZONE);
        List<LocalDate> shown = service.schedule().stream()
                .map(c -> LocalDate.ofInstant(c.startsAt(), DemoClassSchedule.ZONE))
                .toList();
        assertEquals(List.of(day, day.plusDays(1), day.plusDays(2), day.plusDays(3)), shown);
        assertNotEquals(live, liveClass().id);
    }

    private LiveClass liveClass() {
        return classes.findByStatusInOrderByStartsAt(List.of(ClassStatus.LIVE)).get(0);
    }

    /** Pretend the only open page has said nothing for 10 minutes. */
    private Instant goSilent() {
        ClassVisit visit = visits.findAll().get(0);
        // Whole seconds, so the database gives back exactly the same value.
        visit.lastSeenAt = Instant.ofEpochSecond(Instant.now().getEpochSecond() - 600);
        visits.save(visit);
        return visit.lastSeenAt;
    }

    private List<ClassVisit> visitsOf(String studentId) {
        return visits.findByClassIdOrderByJoinedAt(live).stream()
                .filter(v -> v.studentId.equals(studentId))
                .toList();
    }

    private ResultActions as(String user, String path) throws Exception {
        return mvc.perform(get(BASE + path).header(DemoClassroomUserProvider.HEADER, user));
    }

    private ResultActions send(String user, Long classId, String action) throws Exception {
        return mvc.perform(post(BASE + "/classes/" + classId + "/" + action)
                .header(DemoClassroomUserProvider.HEADER, user));
    }
}
