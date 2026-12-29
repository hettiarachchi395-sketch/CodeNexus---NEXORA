package lk.nexora.repo;

import lk.nexora.model.CourseReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    List<CourseReview> findByCourseIdOrderByCreatedAtDesc(String courseId);
    Optional<CourseReview> findByCourseIdAndStudentId(String courseId, String studentId);
}
