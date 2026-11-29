package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Quiz;

public interface QuizRepository extends JpaRepository<Quiz, Long> {}
