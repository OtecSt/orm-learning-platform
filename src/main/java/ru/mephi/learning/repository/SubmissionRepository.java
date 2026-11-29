package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Submission;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
  boolean existsByAssignmentId(long id);

  boolean existsByAssignmentIdAndStudentId(long assignmentId, long studentId);

  java.util.List<Submission> findByStudentId(long studentId);

  java.util.List<Submission> findByAssignmentId(long assignmentId);
}
