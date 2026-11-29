package ru.mephi.learning.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.learning.entity.Profile;

public interface ProfileRepository extends JpaRepository<Profile, Long> {}
