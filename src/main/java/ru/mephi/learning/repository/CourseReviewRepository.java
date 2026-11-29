package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.CourseReview;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {}
