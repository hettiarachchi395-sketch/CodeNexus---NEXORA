package lk.nexora.config;

import lk.nexora.model.Course;
import lk.nexora.model.PredefinedHardwareKit;
import lk.nexora.repo.CourseRepo;
import lk.nexora.repo.PredefinedHardwareKitRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class ModuleDataSeeder {

    @Bean
    CommandLineRunner seedCourseAndHardwareData(CourseRepo courseRepo,
                                                PredefinedHardwareKitRepository kitRepo) {
        return args -> {
            saveCourseIfMissing(courseRepo, "robotics", "Robotics & Arduino",
                    "Hands-on robotics and Arduino coding with real sensor circuits.",
                    "Robotics", "Beginner", "Ms. Nilnuwani", 12, new BigDecimal("4.9"), 24);

            saveCourseIfMissing(courseRepo, "python", "Python Programming",
                    "Start programming with Python for embedded & STEM projects.",
                    "Programming", "Beginner", "Mr. Kasun Perera", 16, new BigDecimal("4.8"), 19);

            saveCourseIfMissing(courseRepo, "circuits", "Circuit Design",
                    "Build and test electronic circuits from scratch.",
                    "Electronics", "Intermediate", "Dr. Aruni K.", 10, new BigDecimal("4.7"), 15);

            saveCourseIfMissing(courseRepo, "iot", "Smart IoT & Sensors",
                    "Connect sensors and ESP32 IoT devices to cloud dashboards.",
                    "IoT", "Advanced", "Ms. Nilnuwani", 12, new BigDecimal("4.9"), 31);

            if (kitRepo.count() == 0) {
                PredefinedHardwareKit k1 = new PredefinedHardwareKit();
                k1.setCourseId("robotics");
                k1.setSku("LZ-KIT-ARD-01");
                k1.setName("Arduino Starter Kit");
                k1.setComponentsSummary("Arduino UNO, breadboard, jumper wires, LED, resistors, ultrasonic sensor");
                k1.setPrice(new BigDecimal("8500.00"));
                k1.setStockQuantity(50);
                kitRepo.save(k1);

                PredefinedHardwareKit k2 = new PredefinedHardwareKit();
                k2.setCourseId("circuits");
                k2.setSku("LZ-KIT-ELC-02");
                k2.setName("Electronics & Circuit Lab Kit");
                k2.setComponentsSummary("830-point breadboard, multimeter, transistors, capacitors, LDR, DC motors");
                k2.setPrice(new BigDecimal("6200.00"));
                k2.setStockQuantity(40);
                kitRepo.save(k2);

                PredefinedHardwareKit k3 = new PredefinedHardwareKit();
                k3.setCourseId("iot");
                k3.setSku("LZ-KIT-ESP-03");
                k3.setName("ESP32 IoT Sensor Kit");
                k3.setComponentsSummary("ESP32 Dev Board, DHT22 temp sensor, OLED display, relay module, jumper pack");
                k3.setPrice(new BigDecimal("9800.00"));
                k3.setStockQuantity(35);
                kitRepo.save(k3);
            }
        };
    }

    private void saveCourseIfMissing(CourseRepo repo, String id, String name, String desc,
                                     String category, String level, String instructor,
                                     int modules, BigDecimal rating, int reviews) {
        Course course = repo.findById(id).orElseGet(() -> new Course(id, name));
        course.name = name;
        course.description = desc;
        course.category = category;
        course.skillLevel = level;
        course.instructorName = instructor;
        course.moduleCount = modules;
        course.isFree = true;
        course.featuredOnHome = true;
        if (course.averageRating == null || course.averageRating.compareTo(BigDecimal.ZERO) == 0) {
            course.averageRating = rating;
            course.reviewCount = reviews;
        }
        repo.save(course);
    }
}
