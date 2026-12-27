package lk.nexora.assessment.service;

import lk.nexora.assessment.dto.GradeRequest;
import lk.nexora.assessment.dto.GradeResponse;
import lk.nexora.assessment.model.*;
import lk.nexora.assessment.repo.AssignmentRepo;
import lk.nexora.assessment.repo.GradeRepo;
import lk.nexora.assessment.repo.SubmissionRepo;
import lk.nexora.assessment.user.CurrentUserProvider;
import lk.nexora.assessment.user.Role;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/** Saving and publishing grades. Only the assignment's instructor may grade, and only submitted work. */
@Service
public class GradeService {

    private static final int MAX_FEEDBACK = 5000;

    private final AssignmentRepo assignments;
    private final SubmissionRepo submissions;
    private final GradeRepo grades;
    private final CurrentUserProvider currentUser;

    public GradeService(AssignmentRepo assignments, SubmissionRepo submissions, GradeRepo grades,
                        CurrentUserProvider currentUser) {
        this.assignments = assignments;
        this.submissions = submissions;
        this.grades = grades;
        this.currentUser = currentUser;
    }

    /** Saves a draft, publishes, or updates a published grade. */
    @Transactional
    public GradeResponse save(Long assignmentId, Long submissionId, GradeRequest request) {
        var user = currentUser.get();
        if (user.role() != Role.INSTRUCTOR) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "You are not allowed to do this.");
        }
        Assignment assignment = assignments.findByIdAndInstructorId(assignmentId, user.id())
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "Assignment not found."));
        // The lock makes a student's replacement wait, so the work cannot change while the grade is saved.
        Submission submission = submissions.findSubmittedForUpdate(submissionId, assignmentId)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "Submission not found."));
        if (!Objects.equals(submission.submittedAt, request.workSubmittedAt())) {
            throw new AssessmentException(HttpStatus.CONFLICT,
                    "The student submitted new work. Open it again before you grade.");
        }

        Grade grade = grades.findBySubmissionId(submissionId).orElse(null);
        if (!Objects.equals(grade == null ? null : grade.version, request.version())) {
            throw new AssessmentException(HttpStatus.CONFLICT,
                    "This grade was changed somewhere else. Open the work again.");
        }
        if (grade == null) {
            grade = new Grade(submissionId, user.id());
        } else if (!request.publish() && grade.isVisibleFor(submission)) {
            throw new AssessmentException(HttpStatus.CONFLICT,
                    "This grade is published. Use Update grade to change it.");
        }

        Map<Long, Integer> marks = checkMarks(assignment, request.marks(), request.publish());
        String feedback = request.feedback() == null ? "" : request.feedback().replace("\r\n", "\n").strip();
        check(feedback.length() <= MAX_FEEDBACK, "The feedback can have at most " + MAX_FEEDBACK + " characters.");

        Instant now = Instant.now();
        grade.marks.clear();
        grade.marks.putAll(marks);
        grade.feedback = feedback;
        grade.workSubmittedAt = submission.submittedAt;
        grade.status = request.publish() ? GradeStatus.PUBLISHED : GradeStatus.DRAFT;
        if (request.publish()) {
            grade.publishedAt = now;
        }
        grade.updatedAt = now; // also moves the version when only the marks changed
        return GradeResponse.from(grades.saveAndFlush(grade), submission);
    }

    /** Each mark is a whole number from 0 to its part's maximum. Publishing needs every part. */
    private static Map<Long, Integer> checkMarks(Assignment assignment, Map<Long, BigDecimal> sent,
                                                 boolean publish) {
        Map<Long, BigDecimal> left = new HashMap<>(sent == null ? Map.of() : sent);
        Map<Long, Integer> marks = new HashMap<>();
        for (AssignmentPart part : assignment.parts) {
            BigDecimal value = left.remove(part.id);
            if (value == null) {
                check(!publish, part.name + " needs a mark before you publish.");
                continue;
            }
            check(value.signum() >= 0 && value.compareTo(BigDecimal.valueOf(part.marks)) <= 0
                            && value.stripTrailingZeros().scale() <= 0,
                    part.name + " needs a whole number from 0 to " + part.marks + ".");
            marks.put(part.id, value.intValueExact());
        }
        check(left.isEmpty(), "A mark was sent for a part this assignment does not have.");
        return marks;
    }

    private static void check(boolean valid, String message) {
        if (!valid) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, message);
        }
    }
}
