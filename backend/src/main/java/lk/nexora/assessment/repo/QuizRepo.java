package lk.nexora.assessment.repo;

import lk.nexora.assessment.model.Quiz;
import lk.nexora.assessment.model.QuizStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuizRepo extends JpaRepository<Quiz, Long> {
    List<Quiz> findByInstructorIdOrderByUpdatedAtDesc(String instructorId);

    Optional<Quiz> findByIdAndInstructorId(Long id, String instructorId);

    Optional<Quiz> findByIdAndStatus(Long id, QuizStatus status);

    List<Quiz> findByStatusOrderByDeadlineAsc(QuizStatus status);
}
