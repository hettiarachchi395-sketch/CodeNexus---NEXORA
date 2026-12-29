package lk.nexora.repo;

import lk.nexora.model.PredefinedHardwareKit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PredefinedHardwareKitRepository extends JpaRepository<PredefinedHardwareKit, Long> {
    Optional<PredefinedHardwareKit> findByCourseId(String courseId);
    Optional<PredefinedHardwareKit> findBySku(String sku);
}
