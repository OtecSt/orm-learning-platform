package ru.mephi.learning.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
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
    name = "course_modules",
    uniqueConstraints = @UniqueConstraint(columnNames = {"course_id", "orderIndex"}))
public class CourseModule extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(nullable = false)
  private Course course;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false)
  private int orderIndex;

  @OneToMany(
      mappedBy = "module",
      fetch = FetchType.LAZY,
      cascade = CascadeType.ALL,
      orphanRemoval = true)
  private List<Lesson> lessons = new ArrayList<>();

  @OneToOne(mappedBy = "module", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
  private Quiz quiz;

  public void addLesson(Lesson lesson) {
    lessons.add(lesson);
    lesson.setModule(this);
  }
}
