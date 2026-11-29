package ru.mephi.learning.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.GradeChange;

public interface GradeChangeRepository extends JpaRepository<GradeChange, Long> {
  List<GradeChange> findBySubmissionIdOrderByIdAsc(long id);
}
