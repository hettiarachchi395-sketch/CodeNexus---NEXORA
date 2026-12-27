package lk.nexora.assessment.repo;

import lk.nexora.assessment.model.Assignment;
import lk.nexora.assessment.model.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepo extends JpaRepository<Assignment, Long> {
    List<Assignment> findByInstructorIdOrderByUpdatedAtDesc(String instructorId);

    Optional<Assignment> findByIdAndInstructorId(Long id, String instructorId);

    Optional<Assignment> findByIdAndStatus(Long id, AssignmentStatus status);

    List<Assignment> findByStatusOrderByDeadlineAsc(AssignmentStatus status);
}
