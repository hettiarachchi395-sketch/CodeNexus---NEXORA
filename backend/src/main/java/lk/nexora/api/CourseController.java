package lk.nexora.api;

import lk.nexora.model.Course;
import lk.nexora.model.CourseReview;
import lk.nexora.model.Enrollment;
import lk.nexora.service.CourseModuleService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "*")
public class CourseController {

    private final CourseModuleService courseService;

    public CourseController(CourseModuleService courseService) {
        this.courseService = courseService;
    }

    // All courses (Catalog)
    @GetMapping
    public List<Course> getAllCourses() {
        return courseService.getAllCourses();
    }

    // Home page featured courses (sorted by latest averageRating)
    @GetMapping("/home")
    public List<Course> getHomeFeaturedCourses() {
        return courseService.getHomeFeaturedCourses();
    }

    // Single course details
    @GetMapping("/{courseId}")
    public Course getCourse(@PathVariable String courseId) {
        return courseService.getCourseById(courseId);
    }

    // Instructor/Admin: Create new free course
    @PostMapping
    public Course createCourse(@RequestBody Course course) {
        return courseService.createCourse(course);
    }

    // Free Enrollment
    @PostMapping("/{courseId}/enroll")
    public Enrollment enrollFree(@PathVariable String courseId, @RequestBody Map<String, String> body) {
        String studentId = body.get("studentId");
        return courseService.enrollFree(courseId, studentId);
    }

    // Student's enrolled courses ("My learning")
    @GetMapping("/student/{studentId}")
    public List<Enrollment> getStudentEnrollments(@PathVariable String studentId) {
        return courseService.getStudentEnrollments(studentId);
    }

    // Mark course 100% completed -> unlocks review
    @PostMapping("/{courseId}/complete")
    public Enrollment markCompleted(@PathVariable String courseId, @RequestBody Map<String, String> body) {
        String studentId = body.get("studentId");
        return courseService.markCourseCompleted(courseId, studentId);
    }

    // Submit course review & rating -> updates Course averageRating for Home page
    @PostMapping("/{courseId}/reviews")
    public CourseReview submitReview(@PathVariable String courseId, @RequestBody Map<String, Object> body) {
        String studentId = (String) body.get("studentId");
        String studentName = (String) body.getOrDefault("studentName", "Student");
        int rating = Integer.parseInt(body.get("rating").toString());
        String comment = (String) body.getOrDefault("comment", "");
        return courseService.submitReview(courseId, studentId, studentName, rating, comment);
    }

    // Get all reviews for a course
    @GetMapping("/{courseId}/reviews")
    public List<CourseReview> getReviews(@PathVariable String courseId) {
        return courseService.getCourseReviews(courseId);
    }
}
