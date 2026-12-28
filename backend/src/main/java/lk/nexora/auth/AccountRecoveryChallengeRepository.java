package lk.nexora.auth;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRecoveryChallengeRepository
        extends JpaRepository<AccountRecoveryChallenge, UUID> {

    Optional<AccountRecoveryChallenge>
        findTopByAccount_IdAndPurposeOrderByCreatedAtDesc(
            Long accountId,
            AccountRecoveryChallenge.Purpose purpose
        );

    long countByAccount_IdAndPurposeAndCreatedAtAfter(
            Long accountId,
            AccountRecoveryChallenge.Purpose purpose,
            Instant since
    );

    @Query("""
        SELECT c.account.username
        FROM AccountRecoveryChallenge c
        WHERE c.id = :id
        """)
    Optional<String> findAccountUsernameById(
            @Param("id") UUID id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT c FROM AccountRecoveryChallenge c
        WHERE c.id = :id
        """)
    Optional<AccountRecoveryChallenge> findForUpdate(
            @Param("id") UUID id
    );
}