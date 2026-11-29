package ru.mephi.learning.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import ru.mephi.learning.entity.Assignment;

public final class AssignmentDto {
  private AssignmentDto() {}

  public record Input(
      @Positive long lessonId,
      @NotBlank @Size(max = 255) String title,
      @NotBlank @Size(max = 10000) String description,
      @NotNull Instant dueDate,
      @Positive int maxScore) {}

  public record View(
      Long id, long lessonId, String title, String description, Instant dueDate, int maxScore) {}

  public static View view(Assignment entity) {
    return new View(
        entity.getId(),
        entity.getLesson().getId(),
        entity.getTitle(),
        entity.getDescription(),
        entity.getDueDate(),
        entity.getMaxScore());
  }
}
