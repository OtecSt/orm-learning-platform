package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.CourseModule;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {}
