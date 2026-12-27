package lk.nexora.assessment.repo;

import jakarta.persistence.LockModeType;
import lk.nexora.assessment.model.Attempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AttemptRepo extends JpaRepository<Attempt, Long> {
    List<Attempt> findByStudentId(String studentId);

    Optional<Attempt> findByQuizIdAndStudentId(Long quizId, String studentId);

    /** Locks the row until the transaction ends, so two requests cannot mark the same attempt. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Attempt a where a.quizId = :quizId and a.studentId = :studentId")
    Optional<Attempt> findForUpdate(@Param("quizId") Long quizId, @Param("studentId") String studentId);
}
