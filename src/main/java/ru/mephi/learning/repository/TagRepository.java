package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Tag;

public interface TagRepository extends JpaRepository<Tag, Long> {}
