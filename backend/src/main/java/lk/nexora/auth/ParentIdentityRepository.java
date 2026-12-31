package lk.nexora.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParentIdentityRepository
        extends JpaRepository<ParentIdentity, Long> {

    Optional<ParentIdentity> findByNicHash(
            String nicHash
    );

    boolean existsByNicHash(
            String nicHash
    );

    Optional<ParentIdentity> findByParent_Id(
            Long parentId
    );

    @Query("""
        SELECT p.parent.username
        FROM ParentIdentity p
        WHERE p.nicHash = :nicHash
    """)
    Optional<String> findUsernameByNicHash(
            @Param("nicHash") String nicHash
    );
}