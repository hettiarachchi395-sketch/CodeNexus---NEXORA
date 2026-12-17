package lk.nexora.repo;

import lk.nexora.model.HardwareOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HardwareOrderRepository extends JpaRepository<HardwareOrder, Long> {
    Optional<HardwareOrder> findByTrackingId(String trackingId);
    List<HardwareOrder> findByStudentId(String studentId);
    List<HardwareOrder> findByOrderStatus(String orderStatus);
}
