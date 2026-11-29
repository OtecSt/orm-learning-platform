package ru.mephi.learning.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "courses")
public class Course extends BaseEntity {

  @Column(nullable = false)
  private String title;

  @Column(nullable = false, length = 10000)
  private String description;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(nullable = false)
  private Category category;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(nullable = false)
  private User teacher;

  @Column(nullable = false)
  private LocalDate startDate;

  @OneToMany(
      mappedBy = "course",
      fetch = FetchType.LAZY,
      cascade = CascadeType.ALL,
      orphanRemoval = true)
  private List<CourseModule> modules = new ArrayList<>();

  @OneToMany(mappedBy = "course", fetch = FetchType.LAZY)
  private List<Enrollment> enrollments = new ArrayList<>();

  @OneToMany(mappedBy = "course", fetch = FetchType.LAZY)
  private List<CourseReview> reviews = new ArrayList<>();

  @ManyToMany(fetch = FetchType.LAZY)
  @JoinTable(
      name = "course_tags",
      joinColumns = @JoinColumn(name = "course_id"),
      inverseJoinColumns = @JoinColumn(name = "tag_id"))
  private Set<Tag> tags = new HashSet<>();

  public void addModule(CourseModule module) {
    modules.add(module);
    module.setCourse(this);
  }
}
