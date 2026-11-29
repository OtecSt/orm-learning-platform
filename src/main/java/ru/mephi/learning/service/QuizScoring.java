package ru.mephi.learning.service;

import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class QuizScoring {
  public Result score(Map<Long, Set<Long>> expected, Map<Long, Set<Long>> selected) {
    if (expected.isEmpty()) {
      throw ApiFailure.conflict("Quiz has no questions");
    }
    if (!expected.keySet().containsAll(selected.keySet())) {
      throw ApiFailure.invalid("Answers contain an unknown question");
    }
    int correct = 0;
    for (var question : expected.entrySet()) {
      if (question.getValue().equals(selected.getOrDefault(question.getKey(), Set.of()))) {
        correct++;
      }
    }
    return new Result(
        correct, expected.size(), Math.round(10000.0 * correct / expected.size()) / 100.0);
  }

  public record Result(int correctAnswers, int totalQuestions, double percentage) {}
}
