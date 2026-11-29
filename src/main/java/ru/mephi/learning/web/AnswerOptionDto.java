package ru.mephi.learning.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.mephi.learning.entity.AnswerOption;

public final class AnswerOptionDto {
  private AnswerOptionDto() {}

  public record Input(
      @Positive long questionId, @NotBlank @Size(max = 5000) String text, boolean correct) {}

  public record View(Long id, long questionId, String text) {}

  public static View view(AnswerOption entity) {
    return new View(entity.getId(), entity.getQuestion().getId(), entity.getText());
  }
}
