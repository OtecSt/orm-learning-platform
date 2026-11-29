package ru.mephi.learning.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.mephi.learning.entity.Role;
import ru.mephi.learning.entity.User;

public final class UserDto {
  private UserDto() {}

  public record Input(
      @NotBlank @Size(max = 255) String name,
      @NotBlank @Size(max = 255) @Email String email,
      @NotNull Role role) {}

  public record View(Long id, String name, String email, Role role) {}

  public static View view(User entity) {
    return new View(entity.getId(), entity.getName(), entity.getEmail(), entity.getRole());
  }
}
