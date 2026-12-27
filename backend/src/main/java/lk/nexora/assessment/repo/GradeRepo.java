package lk.nexora.assessment.repo;

import lk.nexora.assessment.model.Grade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface GradeRepo extends JpaRepository<Grade, Long> {
    Optional<Grade> findBySubmissionId(Long submissionId);

    List<Grade> findBySubmissionIdIn(Collection<Long> submissionIds);
}
