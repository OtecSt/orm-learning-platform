package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Question;

public interface QuestionRepository extends JpaRepository<Question, Long> {}
