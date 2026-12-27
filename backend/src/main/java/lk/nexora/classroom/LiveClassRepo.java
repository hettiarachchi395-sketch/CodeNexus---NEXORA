package lk.nexora.classroom;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LiveClassRepo extends JpaRepository<LiveClass, Long> {

    List<LiveClass> findByStatusInOrderByStartsAt(List<ClassStatus> statuses);

    Optional<LiveClass> findBySampleKey(String sampleKey);

    List<LiveClass> findBySampleKeyIsNotNullAndStatus(ClassStatus status);

    /** Makes join, ping and leave for one class wait for each other, so no row is made twice. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from LiveClass c where c.id = :id")
    Optional<LiveClass> lockById(@Param("id") Long id);
}
