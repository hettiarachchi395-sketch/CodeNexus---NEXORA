package lk.nexora.assessment.repo;

import jakarta.persistence.LockModeType;
import lk.nexora.assessment.model.Submission;
import lk.nexora.assessment.model.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepo extends JpaRepository<Submission, Long> {
    List<Submission> findByStudentId(String studentId);

    Optional<Submission> findByAssignmentIdAndStudentId(Long assignmentId, String studentId);

    /** Locks the row until the transaction ends, so two saves happen one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Submission s where s.assignmentId = :assignmentId and s.studentId = :studentId")
    Optional<Submission> findForUpdate(@Param("assignmentId") Long assignmentId, @Param("studentId") String studentId);

    /** The same lock as findForUpdate, for grading. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Submission s where s.id = :id and s.assignmentId = :assignmentId "
            + "and s.status = lk.nexora.assessment.model.SubmissionStatus.SUBMITTED")
    Optional<Submission> findSubmittedForUpdate(@Param("id") Long id, @Param("assignmentId") Long assignmentId);

    List<Submission> findByAssignmentIdAndStatusOrderBySubmittedAtDesc(Long assignmentId, SubmissionStatus status);

    Optional<Submission> findByIdAndAssignmentIdAndStatus(Long id, Long assignmentId, SubmissionStatus status);
}
