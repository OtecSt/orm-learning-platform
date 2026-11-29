package ru.mephi.learning.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.mephi.learning.entity.CourseModule;

public final class CourseModuleDto {
  private CourseModuleDto() {}

  public record Input(
      @Positive long courseId, @NotBlank @Size(max = 255) String title, @Min(0) int orderIndex) {}

  public record View(Long id, long courseId, String title, int orderIndex) {}

  public static View view(CourseModule entity) {
    return new View(
        entity.getId(), entity.getCourse().getId(), entity.getTitle(), entity.getOrderIndex());
  }
}
