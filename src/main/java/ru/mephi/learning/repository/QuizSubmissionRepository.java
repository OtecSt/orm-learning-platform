package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.QuizSubmission;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {
  boolean existsByQuizId(long quizId);

  java.util.List<QuizSubmission> findByStudentId(long studentId);

  java.util.List<QuizSubmission> findByQuizId(long quizId);
}
