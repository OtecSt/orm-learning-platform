package ru.mephi.learning.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.mephi.learning.entity.Category;

public final class CategoryDto {
  private CategoryDto() {}

  public record Input(@NotBlank @Size(max = 255) String name) {}

  public record View(Long id, String name) {}

  public static View view(Category entity) {
    return new View(entity.getId(), entity.getName());
  }
}
