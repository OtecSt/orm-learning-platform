package ru.mephi.learning.service;

import jakarta.persistence.EntityManager;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.CourseModule;
import ru.mephi.learning.entity.Lesson;
import ru.mephi.learning.entity.Quiz;
import ru.mephi.learning.repository.CourseRepository;
import ru.mephi.learning.web.AssignmentDto;
import ru.mephi.learning.web.CourseDto;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseReadService {
  private final CourseRepository courses;
  private final EntityManager entityManager;
  private final References references;
  private final ru.mephi.learning.repository.QuestionRepository questions;

  public CourseTree structure(long id) {
    var course =
        courses
            .findWithModules(id)
            .orElseThrow(
                () ->
                    new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Course not found"));
    List<Lesson> lessons =
        entityManager
            .createQuery(
                """
                select distinct l from Lesson l left join fetch l.assignments
                where l.module.course.id = :courseId order by l.orderIndex
                """,
                Lesson.class)
            .setParameter("courseId", id)
            .getResultList();
    List<ModuleTree> modules =
        course.getModules().stream()
            .sorted(Comparator.comparingInt(CourseModule::getOrderIndex))
            .map(
                module ->
                    new ModuleTree(
                        module.getId(),
                        module.getTitle(),
                        module.getOrderIndex(),
                        lessons.stream()
                            .filter(lesson -> lesson.getModule().getId().equals(module.getId()))
                            .map(
                                lesson ->
                                    new LessonTree(
                                        lesson.getId(),
                                        lesson.getTitle(),
                                        lesson.getContent(),
                                        lesson.getAssignments().stream()
                                            .map(AssignmentDto::view)
                                            .toList()))
                            .toList()))
            .toList();
    return new CourseTree(
        CourseDto.view(course),
        course.getTags().stream().map(tag -> tag.getId()).sorted().toList(),
        modules);
  }

  public QuizPaper paper(long id) {
    Quiz quiz = references.get(Quiz.class, id);
    return new QuizPaper(
        quiz.getId(),
        quiz.getTitle(),
        questions.findPaper(id).stream()
            .map(
                question ->
                    new QuestionPaper(
                        question.getId(),
                        question.getText(),
                        question.getType().name(),
                        question.getOptions().stream()
                            .map(option -> new OptionPaper(option.getId(), option.getText()))
                            .toList()))
            .toList());
  }

  public record CourseTree(CourseDto.View course, List<Long> tagIds, List<ModuleTree> modules) {}

  public record ModuleTree(long id, String title, int orderIndex, List<LessonTree> lessons) {}

  public record LessonTree(
      long id, String title, String content, List<AssignmentDto.View> assignments) {}

  public record QuizPaper(long id, String title, List<QuestionPaper> questions) {}

  public record QuestionPaper(long id, String text, String type, List<OptionPaper> options) {}

  public record OptionPaper(long id, String text) {}
}
