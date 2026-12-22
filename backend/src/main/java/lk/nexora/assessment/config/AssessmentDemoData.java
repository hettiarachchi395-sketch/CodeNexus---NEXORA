package lk.nexora.assessment.config;

import lk.nexora.assessment.model.Topic;
import lk.nexora.assessment.repo.TopicRepo;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;
import java.util.Map;

/** Demo topics for the courses in SeedData. */
@Configuration
@Profile("demo")
public class AssessmentDemoData {

    private static final Map<String, List<String>> TOPICS = Map.of(
            "robotics", List.of("Arduino basics", "Digital pins", "Sensors", "Servo motors"),
            "python", List.of("Loop basics", "Loop control", "Nested loops", "Functions"),
            "circuits", List.of("Breadboard", "LED circuits", "Resistance", "Sensors"),
            "cpp", List.of("Input and output", "Loops", "Arrays", "Functions"),
            "iot", List.of("ESP32", "Wireless networking", "Sensor data", "Automation"),
            "blockly", List.of("Sequences", "Loops", "Conditions", "Variables"));

    @Bean
    CommandLineRunner seedAssessmentTopics(TopicRepo topics) {
        return args -> TOPICS.forEach((courseId, names) -> names.forEach(name -> {
            if (!topics.existsByCourseIdAndName(courseId, name)) {
                topics.save(new Topic(courseId, name));
            }
        }));
    }
}
