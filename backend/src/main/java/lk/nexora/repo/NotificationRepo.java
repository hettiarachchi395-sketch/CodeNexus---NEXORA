package lk.nexora.repo;

import lk.nexora.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepo
        extends JpaRepository<Notification, Long> {

    List<Notification> findByStudentId(Long studentId);

    List<Notification>
        findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<Notification>
        findByStudentIdAndReadFalse(Long studentId);

    long countByStudentIdAndReadFalse(Long studentId);
}
