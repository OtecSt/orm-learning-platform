package ru.mephi.learning.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import ru.mephi.learning.entity.Course;

public final class CourseDto {
  private CourseDto() {}

  public record Input(
      @NotBlank @Size(max = 255) String title,
      @NotBlank @Size(max = 10000) String description,
      @Positive long categoryId,
      @Positive long teacherId,
      @NotNull LocalDate startDate) {}

  public record View(
      Long id,
      String title,
      String description,
      long categoryId,
      long teacherId,
      LocalDate startDate) {}

  public static View view(Course entity) {
    return new View(
        entity.getId(),
        entity.getTitle(),
        entity.getDescription(),
        entity.getCategory().getId(),
        entity.getTeacher().getId(),
        entity.getStartDate());
  }
}
