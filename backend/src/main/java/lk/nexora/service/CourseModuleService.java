package lk.nexora.service;

import lk.nexora.model.Course;
import lk.nexora.model.CourseReview;
import lk.nexora.model.Enrollment;
import lk.nexora.repo.CourseRepo;
import lk.nexora.repo.CourseReviewRepository;
import lk.nexora.repo.EnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CourseModuleService {

    private final CourseRepo courseRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final CourseReviewRepository reviewRepo;

    public CourseModuleService(CourseRepo courseRepo,
                               EnrollmentRepository enrollmentRepo,
                               CourseReviewRepository reviewRepo) {
        this.courseRepo = courseRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.reviewRepo = reviewRepo;
    }

    public List<Course> getAllCourses() {
        return courseRepo.findAll();
    }

    public List<Course> getHomeFeaturedCourses() {
        return courseRepo.findByFeaturedOnHomeTrueOrderByAverageRatingDesc();
    }

    public Course getCourseById(String courseId) {
        return courseRepo.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found: " + courseId));
    }

    public Course createCourse(Course course) {
        course.isFree = true;
        if (course.averageRating == null) course.averageRating = BigDecimal.ZERO;
        if (course.reviewCount == null) course.reviewCount = 0;
        return courseRepo.save(course);
    }

    // Free Enrollment
    @Transactional
    public Enrollment enrollFree(String courseId, String studentId) {
        getCourseById(courseId);
        return enrollmentRepo.findByStudentIdAndCourseId(studentId, courseId)
                .orElseGet(() -> {
                    Enrollment e = new Enrollment();
                    e.setCourseId(courseId);
                    e.setStudentId(studentId);
                    e.setProgressPercent(0);
                    e.setCompleted(false);
                    return enrollmentRepo.save(e);
                });
    }

    public List<Enrollment> getStudentEnrollments(String studentId) {
        return enrollmentRepo.findByStudentId(studentId);
    }

    // Mark course 100% complete so review unlocks
    @Transactional
    public Enrollment markCourseCompleted(String courseId, String studentId) {
        Enrollment enrollment = enrollmentRepo.findByStudentIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> new RuntimeException("Student is not enrolled in this course"));
        enrollment.setProgressPercent(100);
        enrollment.setCompleted(true);
        enrollment.setCompletedAt(LocalDateTime.now());
        return enrollmentRepo.save(enrollment);
    }

    // Submit Review -> Recalculate averageRating on Course (syncs to Home page)
    @Transactional
    public CourseReview submitReview(String courseId, String studentId, String studentName, int rating, String comment) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }

        Enrollment enrollment = enrollmentRepo.findByStudentIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> new RuntimeException("Enroll in the course before reviewing"));

        if (!Boolean.TRUE.equals(enrollment.getCompleted())) {
            throw new RuntimeException("Complete the course 100% before submitting a review");
        }

        CourseReview review = reviewRepo.findByCourseIdAndStudentId(courseId, studentId)
                .orElseGet(CourseReview::new);

        review.setCourseId(courseId);
        review.setStudentId(studentId);
        review.setStudentName(studentName);
        review.setRating(rating);
        review.setComment(comment);
        CourseReview saved = reviewRepo.save(review);

        // Update Course averageRating & reviewCount for Home & Catalog
        List<CourseReview> allReviews = reviewRepo.findByCourseIdOrderByCreatedAtDesc(courseId);
        double avg = allReviews.stream().mapToInt(CourseReview::getRating).average().orElse(0.0);

        Course course = getCourseById(courseId);
        course.reviewCount = allReviews.size();
        course.averageRating = BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP);
        courseRepo.save(course);

        return saved;
    }

    public List<CourseReview> getCourseReviews(String courseId) {
        return reviewRepo.findByCourseIdOrderByCreatedAtDesc(courseId);
    }
}
