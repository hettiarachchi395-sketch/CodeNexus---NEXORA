package lk.nexora.auth;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ParentChildLinkRepository
        extends JpaRepository<ParentChildLink, Long> {

    List<ParentChildLink>
        findAllByParentNicHashOrderByCreatedAtAsc(
            String parentNicHash
        );

    Optional<ParentChildLink> findByStudent_Id(
            Long studentId
    );

    long countByParentNicHash(
            String parentNicHash
    );
}