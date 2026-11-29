package ru.mephi.learning.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "quiz_submissions")
public class QuizSubmission extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(nullable = false)
  private User student;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(nullable = false)
  private Quiz quiz;

  @Column(nullable = false)
  private Instant takenAt;

  @Column(nullable = false)
  private int correctAnswers;

  @Column(nullable = false)
  private int totalQuestions;

  @Column(nullable = false)
  private double score;
}
