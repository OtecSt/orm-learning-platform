package ru.mephi.learning.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import ru.mephi.learning.entity.CourseReview;

public final class CourseReviewDto {
  private CourseReviewDto() {}

  public record Input(
      @Positive long studentId,
      @Positive long courseId,
      @Min(1) @Max(5) int rating,
      @NotBlank @Size(max = 5000) String comment) {}

  public record View(
      Long id, long studentId, long courseId, int rating, String comment, Instant createdAt) {}

  public static View view(CourseReview entity) {
    return new View(
        entity.getId(),
        entity.getStudent().getId(),
        entity.getCourse().getId(),
        entity.getRating(),
        entity.getComment(),
        entity.getCreatedAt());
  }
}
