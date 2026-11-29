package ru.mephi.learning.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(
    name = "lessons",
    uniqueConstraints = @UniqueConstraint(columnNames = {"module_id", "orderIndex"}))
public class Lesson extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(nullable = false)
  private CourseModule module;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false, length = 20000)
  private String content;

  @Column(nullable = false)
  private String videoUrl;

  @Column(nullable = false)
  private int orderIndex;

  @OneToMany(
      mappedBy = "lesson",
      fetch = FetchType.LAZY,
      cascade = CascadeType.ALL,
      orphanRemoval = true)
  private List<Assignment> assignments = new ArrayList<>();
}
