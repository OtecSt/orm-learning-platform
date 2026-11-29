package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Enrollment;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  java.util.Optional<Enrollment> findByCourseIdAndStudentId(long courseId, long studentId);

  boolean existsByCourseId(long courseId);

  java.util.List<Enrollment> findByStudentId(long studentId);

  java.util.List<Enrollment> findByCourseId(long courseId);
}
