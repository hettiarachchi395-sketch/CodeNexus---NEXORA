package lk.nexora.auth;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InstructorApplicationRepository
        extends JpaRepository<InstructorApplication, Long> {

    boolean existsByInstructor_IdAndStatus(
            Long instructorId,
            InstructorApplication.Status status);

    List<InstructorApplication> findByStatus(
            InstructorApplication.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from InstructorApplication a where a.id = :id")
    Optional<InstructorApplication> findForUpdate(
            @Param("id") Long id);
}