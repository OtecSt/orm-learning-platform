package ru.mephi.learning.config;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.QuestionType;
import ru.mephi.learning.entity.Role;
import ru.mephi.learning.repository.UserRepository;
import ru.mephi.learning.service.AnswerOptionService;
import ru.mephi.learning.service.AssignmentService;
import ru.mephi.learning.service.CategoryService;
import ru.mephi.learning.service.CourseModuleService;
import ru.mephi.learning.service.CourseReviewService;
import ru.mephi.learning.service.CourseService;
import ru.mephi.learning.service.LearningService;
import ru.mephi.learning.service.LessonService;
import ru.mephi.learning.service.ProfileService;
import ru.mephi.learning.service.QuestionService;
import ru.mephi.learning.service.QuizService;
import ru.mephi.learning.service.TagService;
import ru.mephi.learning.service.UserService;
import ru.mephi.learning.web.AnswerOptionDto;
import ru.mephi.learning.web.AssignmentDto;
import ru.mephi.learning.web.CategoryDto;
import ru.mephi.learning.web.CourseDto;
import ru.mephi.learning.web.CourseModuleDto;
import ru.mephi.learning.web.CourseReviewDto;
import ru.mephi.learning.web.LessonDto;
import ru.mephi.learning.web.ProfileDto;
import ru.mephi.learning.web.QuestionDto;
import ru.mephi.learning.web.QuizDto;
import ru.mephi.learning.web.TagDto;
import ru.mephi.learning.web.UserDto;

@Component
@org.springframework.core.annotation.Order(0)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.demo", havingValue = "true")
public class DemoData implements ApplicationRunner {
  private final UserService users;
  private final ProfileService profiles;
  private final CategoryService categories;
  private final TagService tags;
  private final CourseService courses;
  private final CourseModuleService courseModules;
  private final LessonService lessons;
  private final AssignmentService assignments;
  private final QuizService quizzes;
  private final QuestionService questions;
  private final AnswerOptionService answerOptions;
  private final CourseReviewService courseReviews;
  private final UserRepository userRepository;
  private final LearningService learning;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (userRepository.count() > 0) {
      return;
    }
    var teacher =
        users.create(new UserDto.Input("Преподаватель", "teacher@example.test", Role.TEACHER));
    var student = users.create(new UserDto.Input("Анна", "anna@example.test", Role.STUDENT));
    users.create(new UserDto.Input("Иван", "ivan@example.test", Role.STUDENT));
    users.create(new UserDto.Input("Администратор", "admin@example.test", Role.ADMIN));
    profiles.create(new ProfileDto.Input(student.id(), "Изучаю Hibernate", ""));
    var category = categories.create(new CategoryDto.Input("Разработка"));
    var tag = tags.create(new TagDto.Input("Hibernate"));
    var course =
        courses.create(
            new CourseDto.Input(
                "ORM на практике",
                "Связи, транзакции и загрузка данных",
                category.id(),
                teacher.id(),
                LocalDate.now()));
    learning.setTags(course.id(), Set.of(tag.id()));
    var first = courseModules.create(new CourseModuleDto.Input(course.id(), "Модель данных", 1));
    var second = courseModules.create(new CourseModuleDto.Input(course.id(), "Транзакции", 2));
    var lesson =
        lessons.create(
            new LessonDto.Input(
                first.id(), "Связи сущностей", "Разберите владельца связи и mappedBy", "", 1));
    lessons.create(
        new LessonDto.Input(
            second.id(), "Ленивая загрузка", "Проверьте границы persistence context", "", 1));
    var assignment =
        assignments.create(
            new AssignmentDto.Input(
                lesson.id(),
                "Курс и студенты",
                "Спроектируйте Enrollment",
                Instant.now().plusSeconds(604800),
                100));
    var quiz = quizzes.create(new QuizDto.Input(first.id(), "Проверка основ"));
    var question =
        questions.create(
            new QuestionDto.Input(
                quiz.id(), "Что определяет сущность?", QuestionType.SINGLE_CHOICE));
    var answer = answerOptions.create(new AnswerOptionDto.Input(question.id(), "@Entity", true));
    answerOptions.create(new AnswerOptionDto.Input(question.id(), "@Service", false));
    learning.enroll(course.id(), student.id());
    var work =
        learning.submit(assignment.id(), student.id(), "Enrollment содержит две связи ManyToOne.");
    learning.grade(work.id(), teacher.id(), 90, "Добавьте уникальное ограничение пары.");
    learning.takeQuiz(quiz.id(), student.id(), Map.of(question.id(), Set.of(answer.id())));
    courseReviews.create(
        new CourseReviewDto.Input(student.id(), course.id(), 5, "Понятные примеры."));
  }
}
