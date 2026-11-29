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
@Table(name = "grade_changes")
public class GradeChange extends BaseEntity {
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(nullable = false)
  private Submission submission;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(nullable = false)
  private User teacher;

  @Column private Long actorId;

  @Column(nullable = false)
  private Instant changedAt;

  @Column private Integer previousScore;

  @Column(length = 5000)
  private String previousFeedback;

  @Column(nullable = false)
  private int score;

  @Column(length = 5000)
  private String feedback;
}
