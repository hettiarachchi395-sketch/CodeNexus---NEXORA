package lk.nexora.assessment.service;

import lk.nexora.assessment.dto.AssignmentRequest;
import lk.nexora.assessment.dto.AssignmentRequest.PartRequest;
import lk.nexora.assessment.dto.AssignmentSummary;
import lk.nexora.assessment.dto.InstructorAssignmentResponse;
import lk.nexora.assessment.model.Assignment;
import lk.nexora.assessment.model.AssignmentPart;
import lk.nexora.assessment.model.AssignmentStatus;
import lk.nexora.assessment.repo.AssignmentRepo;
import lk.nexora.assessment.user.CurrentUserProvider;
import lk.nexora.assessment.user.Role;
import lk.nexora.repo.CourseRepo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/** Assignments follow the same rules as quizzes: DRAFT, then PUBLISHED and locked, only for the owner. */
@Service
public class AssignmentService {

    private static final int MAX_TITLE = 200;
    private static final int MAX_INSTRUCTIONS = 5000;
    private static final int MAX_PART_NAME = 200;
    private static final int MAX_PART_DESCRIPTION = 1000;
    private static final int MAX_PARTS = 20;
    private static final int MAX_MARKS = 1000;

    private final AssignmentRepo assignments;
    private final CourseRepo courses;
    private final CurrentUserProvider currentUser;

    public AssignmentService(AssignmentRepo assignments, CourseRepo courses, CurrentUserProvider currentUser) {
        this.assignments = assignments;
        this.courses = courses;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<AssignmentSummary> myAssignments() {
        String instructorId = requireInstructor();
        Map<String, String> courseNames = courses.findAll().stream()
                .collect(Collectors.toMap(c -> c.id, c -> c.name));
        return assignments.findByInstructorIdOrderByUpdatedAtDesc(instructorId).stream()
                .map(a -> AssignmentSummary.from(a, courseNames.getOrDefault(a.courseId, a.courseId)))
                .toList();
    }

    @Transactional(readOnly = true)
    public InstructorAssignmentResponse getMine(Long id) {
        return InstructorAssignmentResponse.from(findMine(id));
    }

    @Transactional
    public InstructorAssignmentResponse create(AssignmentRequest request) {
        Assignment assignment = new Assignment(requireInstructor());
        applyDraft(assignment, request);
        return InstructorAssignmentResponse.from(assignments.saveAndFlush(assignment));
    }

    @Transactional
    public InstructorAssignmentResponse update(Long id, AssignmentRequest request) {
        Assignment assignment = findMine(id);
        requireDraft(assignment);
        if (!Objects.equals(assignment.version, request.version())) {
            throw new AssessmentException(HttpStatus.CONFLICT,
                    "This assignment was changed somewhere else. Refresh the page and try again.");
        }
        applyDraft(assignment, request);
        assignment.updatedAt = Instant.now();
        return InstructorAssignmentResponse.from(assignments.saveAndFlush(assignment));
    }

    @Transactional
    public InstructorAssignmentResponse publish(Long id) {
        Assignment assignment = findMine(id);
        requireDraft(assignment);
        checkReadyToPublish(assignment);
        Instant now = Instant.now();
        assignment.status = AssignmentStatus.PUBLISHED;
        assignment.publishedAt = now;
        assignment.updatedAt = now;
        return InstructorAssignmentResponse.from(assignments.saveAndFlush(assignment));
    }

    // ---- Rules ----

    private String requireInstructor() {
        var user = currentUser.get();
        if (user.role() != Role.INSTRUCTOR) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "You are not allowed to do this.");
        }
        return user.id();
    }

    private Assignment findMine(Long id) {
        return assignments.findByIdAndInstructorId(id, requireInstructor())
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "Assignment not found."));
    }

    private static void requireDraft(Assignment assignment) {
        if (assignment.status != AssignmentStatus.DRAFT) {
            throw new AssessmentException(HttpStatus.CONFLICT,
                    "This assignment is already published, so it cannot change.");
        }
    }

    /** A draft may be unfinished, but everything that is filled in must be valid. */
    private void applyDraft(Assignment assignment, AssignmentRequest request) {
        String title = clean(request.title());
        check(!title.isEmpty(), "Add an assignment title.");
        checkLength(title, MAX_TITLE, "The assignment title");
        check(request.courseId() != null && courses.existsById(request.courseId()), "Choose a course.");
        String instructions = clean(request.instructions());
        checkLength(instructions, MAX_INSTRUCTIONS, "The instructions");

        List<PartRequest> items = request.parts() == null ? List.of() : request.parts();
        check(items.size() <= MAX_PARTS, "An assignment can have at most " + MAX_PARTS + " marking parts.");
        List<AssignmentPart> parts = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            parts.add(toPart(items.get(i), "Part " + (i + 1)));
        }

        assignment.title = title;
        assignment.courseId = request.courseId();
        assignment.instructions = instructions;
        assignment.deadline = request.deadline();
        assignment.needsCode = request.needsCode();
        assignment.codeLanguage = request.needsCode() ? request.codeLanguage() : null;
        assignment.needsExplanation = request.needsExplanation();
        assignment.needsMedia = request.needsMedia();
        assignment.parts.clear();
        assignment.parts.addAll(parts);
    }

    private static AssignmentPart toPart(PartRequest item, String label) {
        check(item != null, label + " is empty.");
        AssignmentPart part = new AssignmentPart();
        part.name = clean(item.name());
        checkLength(part.name, MAX_PART_NAME, label + " name");
        part.description = clean(item.description());
        checkLength(part.description, MAX_PART_DESCRIPTION, label + " description");
        check(item.marks() == null || (item.marks() >= 1 && item.marks() <= MAX_MARKS),
                label + " marks must be between 1 and " + MAX_MARKS + ".");
        part.marks = item.marks();
        return part;
    }

    private static void checkReadyToPublish(Assignment assignment) {
        check(!assignment.instructions.isEmpty(), "Add instructions before you publish.");
        check(assignment.deadline != null, "Set a deadline before you publish.");
        check(assignment.deadline.isAfter(Instant.now()), "The deadline must be in the future.");
        check(!assignment.parts.isEmpty(), "Add at least one marking part.");
        for (int i = 0; i < assignment.parts.size(); i++) {
            AssignmentPart part = assignment.parts.get(i);
            String label = "Part " + (i + 1);
            check(!part.name.isEmpty(), label + " needs a name.");
            check(!part.description.isEmpty(), label + " needs a description.");
            check(part.marks != null, label + " needs marks.");
        }
        check(assignment.needsCode || assignment.needsExplanation || assignment.needsMedia,
                "Choose at least one thing students hand in.");
        check(!assignment.needsCode || assignment.codeLanguage != null, "Choose Python or C++ for the code.");
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static void checkLength(String value, int max, String label) {
        check(value.length() <= max, label + " can have at most " + max + " characters.");
    }

    private static void check(boolean valid, String message) {
        if (!valid) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, message);
        }
    }
}
