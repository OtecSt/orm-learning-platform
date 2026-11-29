package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Assignment;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {}
