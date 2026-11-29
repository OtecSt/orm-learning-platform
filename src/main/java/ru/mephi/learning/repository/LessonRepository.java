package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Lesson;

public interface LessonRepository extends JpaRepository<Lesson, Long> {}
