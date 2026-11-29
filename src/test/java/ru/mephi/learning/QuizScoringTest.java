package ru.mephi.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ru.mephi.learning.service.QuizScoring;

class QuizScoringTest {
  private final QuizScoring scoring = new QuizScoring();

  @Test
  void correctAnswerGivesFullScore() {
    assertThat(scoring.score(Map.of(1L, Set.of(2L)), Map.of(1L, Set.of(2L))).percentage())
        .isEqualTo(100);
  }

  @Test
  void missingAnswerGivesZero() {
    assertThat(scoring.score(Map.of(1L, Set.of(2L)), Map.of()).percentage()).isZero();
  }

  @Test
  void extraSelectionDoesNotEarnPartialCredit() {
    assertThat(scoring.score(Map.of(1L, Set.of(2L)), Map.of(1L, Set.of(2L, 3L))).percentage())
        .isZero();
  }

  @Test
  void multipleChoiceRequiresEveryCorrectOption() {
    assertThat(scoring.score(Map.of(1L, Set.of(2L, 3L)), Map.of(1L, Set.of(2L))).percentage())
        .isZero();
  }

  @Test
  void scoreIsRoundedToTwoDecimalPlaces() {
    assertThat(
            scoring
                .score(
                    Map.of(1L, Set.of(2L), 3L, Set.of(4L), 5L, Set.of(6L)), Map.of(1L, Set.of(2L)))
                .percentage())
        .isEqualTo(33.33);
  }

  @Test
  void unknownQuestionIsRejected() {
    assertThatThrownBy(() -> scoring.score(Map.of(1L, Set.of(2L)), Map.of(3L, Set.of(4L))))
        .hasMessageContaining("unknown question");
  }

  @Test
  void emptyQuizIsRejected() {
    assertThatThrownBy(() -> scoring.score(Map.of(), Map.of()))
        .hasMessageContaining("no questions");
  }
}
