package lk.nexora.auth;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ParentLinkRequestRepository
        extends JpaRepository<ParentLinkRequest, Long> {
}