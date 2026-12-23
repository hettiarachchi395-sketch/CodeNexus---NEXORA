package lk.nexora.assessment.repo;

import lk.nexora.assessment.model.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepo extends JpaRepository<Assignment, Long> {
    List<Assignment> findByInstructorIdOrderByUpdatedAtDesc(Long instructorId);

    Optional<Assignment> findByIdAndInstructorId(Long id, Long instructorId);
}
