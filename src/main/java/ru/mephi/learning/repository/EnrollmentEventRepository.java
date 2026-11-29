package ru.mephi.learning.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.EnrollmentEvent;

public interface EnrollmentEventRepository extends JpaRepository<EnrollmentEvent, Long> {
  List<EnrollmentEvent> findByEnrollmentIdOrderByIdAsc(long id);
}
