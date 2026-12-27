package lk.nexora.assessment.service;

import lk.nexora.assessment.dto.GradeResponse;
import lk.nexora.assessment.dto.StudentAssignmentResponse;
import lk.nexora.assessment.dto.StudentAssignmentSummary;
import lk.nexora.assessment.dto.StudentAssignmentSummary.State;
import lk.nexora.assessment.dto.SubmissionResponse;
import lk.nexora.assessment.model.*;
import lk.nexora.assessment.repo.AssignmentRepo;
import lk.nexora.assessment.repo.GradeRepo;
import lk.nexora.assessment.repo.SubmissionMediaRepo;
import lk.nexora.assessment.repo.SubmissionRepo;
import lk.nexora.assessment.user.CurrentUserProvider;
import lk.nexora.assessment.user.Role;
import lk.nexora.repo.CourseRepo;
import lk.nexora.repo.StudentRepo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Handing in assignments. A student only reaches their own work, an instructor only their own assignments. */
@Service
public class SubmissionService {

    private static final int MAX_CODE = 20000;
    private static final int MIN_EXPLANATION = 20;
    private static final int MAX_EXPLANATION = 5000;
    private static final int MAX_FILE_NAME = 200;

    /** A file to send back to the browser. */
    public record Download(String name, String type, byte[] data) {
    }

    private final AssignmentRepo assignments;
    private final SubmissionRepo submissions;
    private final SubmissionMediaRepo media;
    private final CourseRepo courses;
    private final StudentRepo students;
    private final CurrentUserProvider currentUser;
    private final GradeRepo grades;

    public SubmissionService(AssignmentRepo assignments, SubmissionRepo submissions, SubmissionMediaRepo media,
                             CourseRepo courses, StudentRepo students, CurrentUserProvider currentUser,
                             GradeRepo grades) {
        this.assignments = assignments;
        this.submissions = submissions;
        this.media = media;
        this.courses = courses;
        this.students = students;
        this.currentUser = currentUser;
        this.grades = grades;
    }

    // ---- Student ----

    // TODO: when Enrollment is merged, show only assignments of the student's courses.
    @Transactional(readOnly = true)
    public List<StudentAssignmentSummary> list() {
        String studentId = require(Role.STUDENT);
        Instant now = Instant.now();
        Map<String, String> courseNames = courses.findAll().stream()
                .collect(Collectors.toMap(c -> c.id, c -> c.name));
        Map<Long, Submission> mine = submissions.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(s -> s.assignmentId, Function.identity()));

        Map<Long, Grade> myGrades = gradesOf(mine.values());

        return assignments.findByStatusOrderByDeadlineAsc(AssignmentStatus.PUBLISHED).stream()
                .map(a -> {
                    Submission s = mine.get(a.id);
                    Grade grade = s == null ? null : myGrades.get(s.id);
                    boolean graded = grade != null && grade.isVisibleFor(s);
                    return new StudentAssignmentSummary(a.id, a.title,
                            courseNames.getOrDefault(a.courseId, a.courseId), a.totalMarks(), a.deadline,
                            graded ? State.GRADED : state(a, s, now), graded ? grade.total() : null);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentAssignmentResponse get(Long assignmentId) {
        String studentId = require(Role.STUDENT);
        Assignment assignment = findPublished(assignmentId);
        return view(assignment, submissions.findByAssignmentIdAndStudentId(assignmentId, studentId).orElse(null));
    }

    @Transactional
    public StudentAssignmentResponse saveDraft(Long assignmentId, String code, String explanation,
                                               MultipartFile file) {
        String studentId = require(Role.STUDENT);
        Assignment assignment = findPublished(assignmentId);
        requireOpen(assignment);
        Submission submission = submissions.findForUpdate(assignmentId, studentId)
                .orElseGet(() -> new Submission(assignmentId, studentId));
        if (submission.status == SubmissionStatus.SUBMITTED) {
            throw new AssessmentException(HttpStatus.CONFLICT,
                    "You already submitted this work. Press Submit to replace it.");
        }
        return view(assignment, store(assignment, submission, code, explanation, file));
    }

    /** Submits, or replaces the earlier submission. A new file is only needed to change the file. */
    @Transactional
    public StudentAssignmentResponse submit(Long assignmentId, String code, String explanation,
                                            MultipartFile file, boolean ownWork) {
        String studentId = require(Role.STUDENT);
        Assignment assignment = findPublished(assignmentId);
        requireOpen(assignment);
        Submission submission = submissions.findForUpdate(assignmentId, studentId)
                .orElseGet(() -> new Submission(assignmentId, studentId));

        check(!assignment.needsCode || !text(code).isBlank(), "Add your code.");
        check(!assignment.needsExplanation || text(explanation).strip().length() >= MIN_EXPLANATION,
                "Write at least " + MIN_EXPLANATION + " characters of explanation.");
        check(!assignment.needsMedia || file != null || submission.mediaType != null, "Add a photo or video.");
        check(ownWork, "Confirm that this is your own work.");

        submission.status = SubmissionStatus.SUBMITTED;
        submission.submittedAt = Instant.now();
        return view(assignment, store(assignment, submission, code, explanation, file));
    }

    @Transactional(readOnly = true)
    public Download myMedia(Long assignmentId) {
        String studentId = require(Role.STUDENT);
        findPublished(assignmentId);
        return download(submissions.findByAssignmentIdAndStudentId(assignmentId, studentId)
                .orElseThrow(SubmissionService::noFile));
    }

    // ---- Instructor ----

    @Transactional(readOnly = true)
    public List<SubmissionResponse.Row> submitted(Long assignmentId) {
        requireMine(assignmentId);
        List<Submission> work = submissions
                .findByAssignmentIdAndStatusOrderBySubmittedAtDesc(assignmentId, SubmissionStatus.SUBMITTED);
        Map<Long, Grade> given = gradesOf(work);
        return work.stream()
                .map(s -> {
                    Grade grade = given.get(s.id);
                    GradeResponse.State state = GradeResponse.state(grade, s);
                    // An outdated total belongs to other work, so it is not shown in the list.
                    Integer total = state == GradeResponse.State.DRAFT || state == GradeResponse.State.PUBLISHED
                            ? grade.total() : null;
                    return new SubmissionResponse.Row(s.id, studentName(s.studentId), s.submittedAt, state, total);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public SubmissionResponse submission(Long assignmentId, Long submissionId) {
        Submission s = findSubmitted(assignmentId, submissionId);
        return new SubmissionResponse(s.id, studentName(s.studentId), s.submittedAt, s.code, s.explanation,
                SubmissionResponse.MediaInfo.from(s),
                grades.findBySubmissionId(s.id).map(g -> GradeResponse.from(g, s)).orElse(null));
    }

    @Transactional(readOnly = true)
    public Download submissionMedia(Long assignmentId, Long submissionId) {
        return download(findSubmitted(assignmentId, submissionId));
    }

    // ---- Rules ----

    /** Checks what was sent and saves it. A draft may be unfinished, but what is filled in must be valid. */
    private Submission store(Assignment assignment, Submission submission, String code, String explanation,
                             MultipartFile file) {
        String newCode = text(code);
        String newExplanation = text(explanation).strip();

        check(assignment.needsCode || newCode.isBlank(), "This assignment does not ask for code.");
        check(assignment.needsExplanation || newExplanation.isEmpty(),
                "This assignment does not ask for an explanation.");
        check(assignment.needsMedia || file == null, "This assignment does not ask for a photo or video.");
        check(newCode.length() <= MAX_CODE, "The code can have at most " + MAX_CODE + " characters.");
        check(newExplanation.length() <= MAX_EXPLANATION,
                "The explanation can have at most " + MAX_EXPLANATION + " characters.");

        byte[] bytes = null;
        if (file != null) {
            bytes = read(file);
            String type = MediaCheck.detect(bytes);
            check(type != null, "Use a JPG, PNG or WEBP photo, or an MP4, MOV or WEBM video.");
            submission.mediaName = fileName(file.getOriginalFilename());
            submission.mediaType = type;
            submission.mediaSize = (long) bytes.length;
        }

        submission.code = assignment.needsCode ? newCode : "";
        submission.explanation = newExplanation;
        submission.updatedAt = Instant.now();
        Submission saved = submissions.saveAndFlush(submission);
        if (bytes != null) {
            media.save(new SubmissionMedia(saved.id, bytes));
        }
        return saved;
    }

    private static byte[] read(MultipartFile file) {
        check(!file.isEmpty(), "The file is empty.");
        if (file.getSize() > SubmissionMedia.MAX_BYTES) {
            throw new AssessmentException(HttpStatus.PAYLOAD_TOO_LARGE, "The file can be at most 20 MB.");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "The file could not be read. Try again.");
        }
    }

    /** Only the last part of the name, without control characters. It is shown, never used as a path. */
    private static String fileName(String original) {
        String name = original == null ? "" : original;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1)
                .replaceAll("\\p{Cntrl}", "")
                .strip();
        if (name.length() > MAX_FILE_NAME) {
            name = name.substring(name.length() - MAX_FILE_NAME); // keeps the ending, such as .jpg
        }
        return name.isEmpty() ? "upload" : name;
    }

    /** Browsers send a new line as two characters in form uploads. Keep it as one. */
    private static String text(String value) {
        return value == null ? "" : value.replace("\r\n", "\n");
    }

    private static State state(Assignment assignment, Submission submission, Instant now) {
        if (submission != null && submission.status == SubmissionStatus.SUBMITTED) {
            return State.SUBMITTED;
        }
        if (!now.isBefore(assignment.deadline)) {
            return State.CLOSED;
        }
        return submission == null ? State.NOT_STARTED : State.DRAFT;
    }

    private StudentAssignmentResponse view(Assignment a, Submission s) {
        String courseName = courses.findById(a.courseId).map(c -> c.name).orElse(a.courseId);
        StudentAssignmentResponse.Work work = s == null ? null : work(a, s);
        return new StudentAssignmentResponse(a.id, a.title, courseName, a.instructions, a.deadline, a.totalMarks(),
                a.needsCode, a.codeLanguage, a.needsExplanation, a.needsMedia,
                a.parts.stream()
                        .map(p -> new StudentAssignmentResponse.PartItem(p.name, p.description, p.marks))
                        .toList(),
                Instant.now().isBefore(a.deadline), work);
    }

    private StudentAssignmentResponse.Work work(Assignment a, Submission s) {
        Grade grade = grades.findBySubmissionId(s.id).orElse(null);
        boolean visible = grade != null && grade.isVisibleFor(s);
        boolean regrading = grade != null && grade.publishedAt != null && !grade.isFor(s);
        return new StudentAssignmentResponse.Work(s.status, s.code, s.explanation,
                SubmissionResponse.MediaInfo.from(s), s.submittedAt, visible ? gradeView(a, grade) : null,
                regrading);
    }

    private static StudentAssignmentResponse.Grade gradeView(Assignment a, Grade grade) {
        return new StudentAssignmentResponse.Grade(a.parts.stream()
                .map(p -> new StudentAssignmentResponse.GradedPart(p.name, grade.marks.get(p.id), p.marks))
                .toList(), grade.total(), grade.feedback);
    }

    private Map<Long, Grade> gradesOf(Collection<Submission> work) {
        return grades.findBySubmissionIdIn(work.stream().map(s -> s.id).toList()).stream()
                .collect(Collectors.toMap(g -> g.submissionId, Function.identity()));
    }

    private static void requireOpen(Assignment assignment) {
        if (!Instant.now().isBefore(assignment.deadline)) {
            throw new AssessmentException(HttpStatus.CONFLICT,
                    "The deadline has passed, so your work can no longer change.");
        }
    }

    /** The user id always comes from the server, never from the request. */
    private String require(Role role) {
        var user = currentUser.get();
        if (user.role() != role) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "You are not allowed to do this.");
        }
        return user.id();
    }

    private Assignment findPublished(Long assignmentId) {
        return assignments.findByIdAndStatus(assignmentId, AssignmentStatus.PUBLISHED)
                .orElseThrow(SubmissionService::noAssignment);
    }

    private void requireMine(Long assignmentId) {
        assignments.findByIdAndInstructorId(assignmentId, require(Role.INSTRUCTOR))
                .orElseThrow(SubmissionService::noAssignment);
    }

    /** Drafts are private to the student, so the instructor only finds submitted work. */
    private Submission findSubmitted(Long assignmentId, Long submissionId) {
        requireMine(assignmentId);
        return submissions.findByIdAndAssignmentIdAndStatus(submissionId, assignmentId, SubmissionStatus.SUBMITTED)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "Submission not found."));
    }

    private Download download(Submission submission) {
        if (submission.mediaType == null) {
            throw noFile();
        }
        byte[] data = media.findById(submission.id).orElseThrow(SubmissionService::noFile).data;
        return new Download(submission.mediaName, submission.mediaType, data);
    }

    private String studentName(String studentId) {
        return students.findById(studentId).map(s -> s.name).orElse("Student " + studentId);
    }

    private static void check(boolean valid, String message) {
        if (!valid) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private static AssessmentException noAssignment() {
        return new AssessmentException(HttpStatus.NOT_FOUND, "Assignment not found.");
    }

    private static AssessmentException noFile() {
        return new AssessmentException(HttpStatus.NOT_FOUND, "There is no file.");
    }
}
