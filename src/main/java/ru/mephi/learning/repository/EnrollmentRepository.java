package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Enrollment;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
  @org.springframework.data.jpa.repository.Query(
      "select e from Enrollment e where e.course.id = :courseId and e.student.id = :studentId")
  java.util.Optional<Enrollment> findHistory(long courseId, long studentId);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  java.util.Optional<Enrollment> findByCourseIdAndStudentId(long courseId, long studentId);

  boolean existsByCourseId(long courseId);

  java.util.List<Enrollment> findByStudentId(long studentId);

  java.util.List<Enrollment> findByCourseId(long courseId);
}
