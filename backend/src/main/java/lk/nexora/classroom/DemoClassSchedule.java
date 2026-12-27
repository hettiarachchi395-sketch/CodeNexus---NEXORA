package lk.nexora.classroom;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * DEMO ONLY. Keeps the sample schedule up to date when the backend starts and again
 * after midnight: one live class today and three classes in the coming days.
 * The live class gets a new row each day, so each day keeps its own attendance.
 * Nothing is ever deleted.
 */
@Component
@Profile("demo")
public class DemoClassSchedule implements ApplicationRunner {

    static final ZoneId ZONE = ZoneId.of("Asia/Colombo");

    private final LiveClassRepo classes;

    public DemoClassSchedule(LiveClassRepo classes) {
        this.classes = classes;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        refresh(Instant.now());
    }

    @Scheduled(cron = "5 0 0 * * *", zone = "Asia/Colombo")
    @Transactional
    public void afterMidnight() {
        refresh(Instant.now());
    }

    void refresh(Instant now) {
        LocalDate today = LocalDate.ofInstant(now, ZONE);

        for (LiveClass old : classes.findBySampleKeyIsNotNullAndStatus(ClassStatus.LIVE)) {
            if (LocalDate.ofInstant(old.startsAt, ZONE).isBefore(today)) {
                old.status = ClassStatus.ENDED;
                old.endedAt = now;
                classes.save(old);
            }
        }

        String todayKey = "robotics:" + today;
        if (classes.findBySampleKey(todayKey).isEmpty()) {
            LiveClass live = sample(todayKey, "Robotics Lab", "LED circuits with Arduino", "100", "Ms. Nethmi");
            live.startsAt = now.truncatedTo(ChronoUnit.MINUTES);
            live.startedAt = live.startsAt;
            live.status = ClassStatus.LIVE;
            classes.save(live);
        }

        upcoming("python", "Python Programming", "Functions and return values", "101", "Mr. Kasun",
                at(today.plusDays(1), 16, 0));
        upcoming("iot", "Smart IoT and Sensors", "Measuring distance", "100", "Ms. Nethmi",
                at(today.plusDays(2), 17, 30));
        upcoming("cpp", "C++ Foundations", "Arrays", "101", "Mr. Kasun",
                at(today.plusDays(3), 9, 0));
    }

    /** A class that has not started has no attendance, so its date can simply move forward. */
    private void upcoming(String key, String course, String topic, String teacherId, String teacherName,
                          Instant startsAt) {
        LiveClass row = classes.findBySampleKey(key)
                .orElseGet(() -> sample(key, course, topic, teacherId, teacherName));
        if (row.status != null && row.status != ClassStatus.SCHEDULED) {
            return;
        }
        row.status = ClassStatus.SCHEDULED;
        row.startsAt = startsAt;
        classes.save(row);
    }

    private static LiveClass sample(String key, String course, String topic, String teacherId, String teacherName) {
        LiveClass row = new LiveClass();
        row.sampleKey = key;
        row.courseName = course;
        row.topic = topic;
        row.teacherId = teacherId;
        row.teacherName = teacherName;
        row.lengthMinutes = 60;
        return row;
    }

    private static Instant at(LocalDate day, int hour, int minute) {
        return day.atTime(LocalTime.of(hour, minute)).atZone(ZONE).toInstant();
    }
}
