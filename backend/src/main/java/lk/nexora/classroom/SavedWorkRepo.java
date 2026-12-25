package lk.nexora.classroom;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedWorkRepo extends JpaRepository<SavedWork, Long> {

    List<SavedWork> findByStudentId(String studentId);

    Optional<SavedWork> findByStudentIdAndKind(String studentId, WorkKind kind);
}
