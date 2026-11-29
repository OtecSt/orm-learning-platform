package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Course;

public interface CourseRepository extends JpaRepository<Course, Long> {
  @org.springframework.data.jpa.repository.Query(
      "select distinct c from Course c left join fetch c.modules where c.id = :id")
  java.util.Optional<Course> findWithModules(long id);
}
