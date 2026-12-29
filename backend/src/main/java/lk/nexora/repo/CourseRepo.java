package lk.nexora.repo;

import lk.nexora.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CourseRepo extends JpaRepository<Course, String> {
    List<Course> findByFeaturedOnHomeTrueOrderByAverageRatingDesc();
    List<Course> findByCategoryIgnoreCase(String category);
}
