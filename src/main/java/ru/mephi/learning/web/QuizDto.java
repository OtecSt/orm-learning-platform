package ru.mephi.learning.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.mephi.learning.entity.Quiz;

public final class QuizDto {
  private QuizDto() {}

  public record Input(@Positive long moduleId, @NotBlank @Size(max = 255) String title) {}

  public record View(Long id, long moduleId, String title) {}

  public static View view(Quiz entity) {
    return new View(entity.getId(), entity.getModule().getId(), entity.getTitle());
  }
}
