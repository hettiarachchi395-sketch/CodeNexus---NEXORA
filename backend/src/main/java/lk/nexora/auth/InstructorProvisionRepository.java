package lk.nexora.auth;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InstructorProvisionRepository
        extends JpaRepository<InstructorProvision, Long> {

    boolean existsByRegistrationIdHash(String registrationIdHash);

    List<InstructorProvision> findAllByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p FROM InstructorProvision p
        WHERE p.registrationIdHash = :codeHash
        """)
    Optional<InstructorProvision> findForUpdate(
            @Param("codeHash") String codeHash);
}
