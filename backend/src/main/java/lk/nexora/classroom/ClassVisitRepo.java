package lk.nexora.classroom;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ClassVisitRepo extends JpaRepository<ClassVisit, Long> {

    Optional<ClassVisit> findByClassIdAndStudentIdAndLeftAtIsNull(Long classId, String studentId);

    List<ClassVisit> findByClassIdOrderByJoinedAt(Long classId);

    /** Students who are in the class and were heard from after the cutoff. */
    long countByClassIdAndLeftAtIsNullAndLastSeenAtAfter(Long classId, Instant cutoff);

    /** A silent student left when they were last heard from. */
    @Modifying
    @Query("update ClassVisit v set v.leftAt = v.lastSeenAt where v.leftAt is null and v.lastSeenAt <= :cutoff")
    int closeSilent(@Param("cutoff") Instant cutoff);
}
