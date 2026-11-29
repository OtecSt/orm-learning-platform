package ru.mephi.learning.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.mephi.learning.entity.Profile;

public final class ProfileDto {
  private ProfileDto() {}

  public record Input(
      @Positive long userId,
      @NotNull @Size(max = 255) String bio,
      @NotNull @Size(max = 255) String avatarUrl) {}

  public record View(Long id, long userId, String bio, String avatarUrl) {}

  public static View view(Profile entity) {
    return new View(
        entity.getId(), entity.getUser().getId(), entity.getBio(), entity.getAvatarUrl());
  }
}
