package lk.nexora.assessment.repo;

import lk.nexora.assessment.model.Topic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TopicRepo extends JpaRepository<Topic, Long> {
    List<Topic> findByCourseIdOrderById(String courseId);

    boolean existsByCourseIdAndName(String courseId, String name);
}
