package ru.mephi.learning.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.mephi.learning.entity.AnswerOption;
import ru.mephi.learning.entity.Assignment;
import ru.mephi.learning.entity.Category;
import ru.mephi.learning.entity.Course;
import ru.mephi.learning.entity.CourseModule;
import ru.mephi.learning.entity.CourseReview;
import ru.mephi.learning.entity.Lesson;
import ru.mephi.learning.entity.Question;
import ru.mephi.learning.entity.Quiz;
import ru.mephi.learning.entity.Role;
import ru.mephi.learning.entity.Tag;
import ru.mephi.learning.entity.User;

@Component
@RequiredArgsConstructor
public class ModelRules {
  private final EntityManager entityManager;
  private final References references;

  public void validate(Object entity) {
    if (entity instanceof Question || entity instanceof AnswerOption) {
      beforeChange(entity);
    }
    if (entity instanceof Course course && course.getTeacher().getRole() != Role.TEACHER) {
      throw ApiFailure.invalid("Course teacher must have the TEACHER role");
    }
    if (entity instanceof Assignment assignment) {
      Long invalid =
          entityManager
              .createQuery(
                  "select count(s) from Submission s where s.assignment.id = :id and s.score > :max",
                  Long.class)
              .setParameter("id", assignment.getId())
              .setParameter("max", assignment.getMaxScore())
              .getSingleResult();
      if (invalid > 0) {
        throw ApiFailure.conflict("Maximum score cannot be lower than an existing grade");
      }
    }
    if (entity instanceof CourseReview review) {
      if (review.getStudent().getRole() != Role.STUDENT) {
        throw ApiFailure.invalid("Only students can review courses");
      }
      Long enrolled =
          entityManager
              .createQuery(
                  "select count(e) from Enrollment e where e.student.id = :student and e.course.id = :course",
                  Long.class)
              .setParameter("student", review.getStudent().getId())
              .setParameter("course", review.getCourse().getId())
              .getSingleResult();
      if (enrolled == 0) {
        throw ApiFailure.forbidden("Review requires enrollment");
      }
    }
  }

  public void beforeDelete(Object entity) {
    beforeChange(entity);
    if (entity instanceof User user) {
      requireNoHistory("select count(p) from Profile p where p.user.id = :id", user.getId());
      requireNoHistory("select count(c) from Course c where c.teacher.id = :id", user.getId());
      requireNoHistory("select count(e) from Enrollment e where e.student.id = :id", user.getId());
      requireNoHistory("select count(s) from Submission s where s.student.id = :id", user.getId());
      requireNoHistory(
          "select count(s) from QuizSubmission s where s.student.id = :id", user.getId());
      requireNoHistory(
          "select count(r) from CourseReview r where r.student.id = :id", user.getId());
    }
    if (entity instanceof Category category) {
      requireNoHistory("select count(c) from Course c where c.category.id = :id", category.getId());
    }
    if (entity instanceof Tag tag) {
      requireNoHistory("select count(c) from Course c join c.tags t where t.id = :id", tag.getId());
    }
    if (entity instanceof Course course) {
      requireNoHistory("select count(e) from Enrollment e where e.course.id = :id", course.getId());
      requireNoHistory(
          "select count(r) from CourseReview r where r.course.id = :id", course.getId());
    }
    if (entity instanceof CourseModule module) {
      requireNoHistory(
          "select count(s) from Submission s where s.assignment.lesson.module.id = :id",
          module.getId());
      requireNoHistory(
          "select count(s) from QuizSubmission s where s.quiz.module.id = :id", module.getId());
    }
    if (entity instanceof Lesson lesson) {
      requireNoHistory(
          "select count(s) from Submission s where s.assignment.lesson.id = :id", lesson.getId());
    }
    if (entity instanceof Assignment assignment) {
      requireNoHistory(
          "select count(s) from Submission s where s.assignment.id = :id", assignment.getId());
    }
  }

  private void requireNoHistory(String query, long id) {
    if (entityManager.createQuery(query, Long.class).setParameter("id", id).getSingleResult() > 0) {
      throw ApiFailure.conflict("Cannot delete content with learning history");
    }
  }

  public void beforeChange(Object entity) {
    Quiz quiz = null;
    if (entity instanceof Quiz value) {
      quiz = value;
    } else if (entity instanceof Question value) {
      quiz = value.getQuiz();
    } else if (entity instanceof AnswerOption value) {
      quiz = value.getQuestion().getQuiz();
    }
    if (quiz != null) {
      references.lock(Quiz.class, quiz.getId());
      long attempts =
          entityManager
              .createQuery(
                  "select count(s) from QuizSubmission s where s.quiz.id = :id", Long.class)
              .setParameter("id", quiz.getId())
              .getSingleResult();
      if (attempts > 0) {
        throw ApiFailure.conflict("Quiz content is frozen after the first attempt");
      }
    }
  }
}
