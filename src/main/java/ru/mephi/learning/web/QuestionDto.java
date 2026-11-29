package ru.mephi.learning.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.mephi.learning.entity.Question;
import ru.mephi.learning.entity.QuestionType;

public final class QuestionDto {
  private QuestionDto() {}

  public record Input(
      @Positive long quizId, @NotBlank @Size(max = 5000) String text, @NotNull QuestionType type) {}

  public record View(Long id, long quizId, String text, QuestionType type) {}

  public static View view(Question entity) {
    return new View(entity.getId(), entity.getQuiz().getId(), entity.getText(), entity.getType());
  }
}
