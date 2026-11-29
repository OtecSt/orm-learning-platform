package ru.mephi.learning.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.learning.entity.Question;

public interface QuestionRepository extends JpaRepository<Question, Long> {
  @Query(
      "select distinct q from Question q left join fetch q.options where q.quiz.id = :quizId order by q.id")
  List<Question> findPaper(long quizId);
}
