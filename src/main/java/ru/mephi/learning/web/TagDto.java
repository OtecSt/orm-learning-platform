package ru.mephi.learning.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.mephi.learning.entity.Tag;

public final class TagDto {
  private TagDto() {}

  public record Input(@NotBlank @Size(max = 255) String name) {}

  public record View(Long id, String name) {}

  public static View view(Tag entity) {
    return new View(entity.getId(), entity.getName());
  }
}
