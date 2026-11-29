package ru.mephi.learning.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.AnswerOption;
import ru.mephi.learning.entity.Assignment;
import ru.mephi.learning.entity.Course;
import ru.mephi.learning.entity.CourseModule;
import ru.mephi.learning.entity.CourseReview;
import ru.mephi.learning.entity.Lesson;
import ru.mephi.learning.entity.Profile;
import ru.mephi.learning.entity.Question;
import ru.mephi.learning.entity.Quiz;
import ru.mephi.learning.entity.Submission;
import ru.mephi.learning.service.References;

@Component("access")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserAccess {
  private final References references;

  public boolean admin() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    return auth != null
        && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
  }

  public boolean self(long id) {
    if (admin()) {
      return true;
    }
    var auth = SecurityContextHolder.getContext().getAuthentication();
    return auth != null && auth.isAuthenticated() && auth.getName().equals(Long.toString(id));
  }

  public boolean teacher(long courseId) {
    return admin() || self(references.get(Course.class, courseId).getTeacher().getId());
  }

  public boolean edit(String kind, long id) {
    if (admin()) {
      return true;
    }
    return switch (kind) {
      case "course" -> teacher(id);
      case "module" -> teacher(references.get(CourseModule.class, id).getCourse().getId());
      case "lesson" -> edit("module", references.get(Lesson.class, id).getModule().getId());
      case "assignment" -> edit("lesson", references.get(Assignment.class, id).getLesson().getId());
      case "quiz" -> edit("module", references.get(Quiz.class, id).getModule().getId());
      case "question" -> edit("quiz", references.get(Question.class, id).getQuiz().getId());
      case "option" ->
          edit("question", references.get(AnswerOption.class, id).getQuestion().getId());
      case "profile" -> self(references.get(Profile.class, id).getUser().getId());
      case "review" -> self(references.get(CourseReview.class, id).getStudent().getId());
      case "submission" -> {
        var work = references.get(Submission.class, id);
        yield self(work.getStudent().getId()) || edit("assignment", work.getAssignment().getId());
      }
      default -> false;
    };
  }
}
