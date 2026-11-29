package ru.mephi.learning.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "users")
public class User extends BaseEntity {

  @Column(nullable = false)
  private String name;

  @Column(nullable = false, unique = true)
  private String email;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Role role;

  @Column private String passwordHash;

  @OneToMany(mappedBy = "teacher", fetch = FetchType.LAZY)
  private List<Course> coursesTaught = new ArrayList<>();

  @OneToMany(mappedBy = "student", fetch = FetchType.LAZY)
  private List<Enrollment> enrollments = new ArrayList<>();

  @OneToMany(mappedBy = "student", fetch = FetchType.LAZY)
  private List<Submission> submissions = new ArrayList<>();

  @OneToMany(mappedBy = "student", fetch = FetchType.LAZY)
  private List<QuizSubmission> quizResults = new ArrayList<>();

  @OneToMany(mappedBy = "student", fetch = FetchType.LAZY)
  private List<CourseReview> reviews = new ArrayList<>();

  @OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
  private Profile profile;
}
