package lk.nexora.repo;

import lk.nexora.model.HardwareOrder;
import lk.nexora.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByPaymentReference(String paymentReference);
    Optional<Payment> findByOrderId(Long orderId);

}
