package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {}
