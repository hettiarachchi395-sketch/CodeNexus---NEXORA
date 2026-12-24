package lk.nexora.auth;

import jakarta.persistence.LockModeType;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdminInvitationRepository
        extends JpaRepository<AdminInvitation, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from AdminInvitation i where i.codeHash = :codeHash")
    Optional<AdminInvitation> findForUpdate(
            @Param("codeHash") String codeHash);
}