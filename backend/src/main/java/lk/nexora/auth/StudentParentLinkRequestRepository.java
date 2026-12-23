package lk.nexora.auth;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentParentLinkRequestRepository
        extends JpaRepository<StudentParentLinkRequest, Long> {
}