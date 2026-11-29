package ru.mephi.learning.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "assignments")
public class Assignment extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(nullable = false)
  private Lesson lesson;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false, length = 10000)
  private String description;

  @Column(nullable = false)
  private Instant dueDate;

  @Column(nullable = false)
  private int maxScore;

  @OneToMany(mappedBy = "assignment", fetch = FetchType.LAZY)
  private List<Submission> submissions = new ArrayList<>();
}
