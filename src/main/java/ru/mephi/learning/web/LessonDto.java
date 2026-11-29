package ru.mephi.learning.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.mephi.learning.entity.Lesson;

public final class LessonDto {
  private LessonDto() {}

  public record Input(
      @Positive long moduleId,
      @NotBlank @Size(max = 255) String title,
      @NotBlank @Size(max = 20000) String content,
      @NotNull @Size(max = 255) String videoUrl,
      @Min(0) int orderIndex) {}

  public record View(
      Long id, long moduleId, String title, String content, String videoUrl, int orderIndex) {}

  public static View view(Lesson entity) {
    return new View(
        entity.getId(),
        entity.getModule().getId(),
        entity.getTitle(),
        entity.getContent(),
        entity.getVideoUrl(),
        entity.getOrderIndex());
  }
}
