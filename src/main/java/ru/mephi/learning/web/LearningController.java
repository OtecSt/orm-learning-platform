package ru.mephi.learning.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.learning.service.LearningService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class LearningController {
  private final LearningService service;

  @PostMapping("/courses/{courseId}/enrollments")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("@access.self(#input.studentId())")
  public LearningService.EnrollmentView enroll(
      @PathVariable long courseId, @Valid @RequestBody StudentInput input) {
    return service.enroll(courseId, input.studentId());
  }

  @DeleteMapping("/courses/{courseId}/enrollments/{studentId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("@access.self(#studentId)")
  public void unsubscribe(@PathVariable long courseId, @PathVariable long studentId) {
    service.unsubscribe(courseId, studentId);
  }

  @GetMapping("/courses/{courseId}/enrollments")
  @PreAuthorize("@access.teacher(#courseId)")
  public List<LearningService.EnrollmentView> students(@PathVariable long courseId) {
    return service.courseStudents(courseId);
  }

  @GetMapping("/users/{studentId}/enrollments")
  @PreAuthorize("@access.self(#studentId)")
  public List<LearningService.EnrollmentView> courses(@PathVariable long studentId) {
    return service.studentCourses(studentId);
  }

  @PostMapping("/assignments/{assignmentId}/submissions")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("@access.self(#input.studentId())")
  public LearningService.SubmissionView submit(
      @PathVariable long assignmentId, @Valid @RequestBody WorkInput input) {
    return service.submit(assignmentId, input.studentId(), input.content());
  }

  @PutMapping("/submissions/{id}/grade")
  @PreAuthorize("@access.self(#input.teacherId()) and @access.edit('submission', #id)")
  public LearningService.SubmissionView grade(
      @PathVariable long id, @Valid @RequestBody GradeInput input) {
    return service.grade(id, input.teacherId(), input.score(), input.feedback());
  }

  @GetMapping("/assignments/{assignmentId}/submissions")
  @PreAuthorize("@access.edit('assignment', #assignmentId)")
  public List<LearningService.SubmissionView> assignmentWork(@PathVariable long assignmentId) {
    return service.assignmentWork(assignmentId);
  }

  @GetMapping("/users/{studentId}/submissions")
  @PreAuthorize("@access.self(#studentId)")
  public List<LearningService.SubmissionView> studentWork(@PathVariable long studentId) {
    return service.studentWork(studentId);
  }

  @PostMapping("/quizzes/{quizId}/attempts")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("@access.self(#input.studentId())")
  public LearningService.QuizResult takeQuiz(
      @PathVariable long quizId, @Valid @RequestBody AttemptInput input) {
    return service.takeQuiz(quizId, input.studentId(), input.answers());
  }

  @GetMapping("/quizzes/{quizId}/attempts")
  @PreAuthorize("@access.edit('quiz', #quizId)")
  public List<LearningService.QuizResult> quizResults(@PathVariable long quizId) {
    return service.quizResults(quizId);
  }

  @GetMapping("/users/{studentId}/quiz-results")
  @PreAuthorize("@access.self(#studentId)")
  public List<LearningService.QuizResult> studentResults(@PathVariable long studentId) {
    return service.studentResults(studentId);
  }

  @PutMapping("/courses/{courseId}/tags")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("@access.teacher(#courseId)")
  public void tags(@PathVariable long courseId, @Valid @RequestBody TagInput input) {
    service.setTags(courseId, input.tagIds());
  }

  @GetMapping("/submissions/{id}/grade-history")
  @PreAuthorize("@access.edit('submission', #id)")
  public List<LearningService.GradeHistory> gradeHistory(@PathVariable long id) {
    return service.gradeHistory(id);
  }

  @GetMapping("/courses/{courseId}/enrollments/{studentId}/history")
  @PreAuthorize("@access.self(#studentId) or @access.teacher(#courseId)")
  public List<LearningService.EnrollmentHistory> enrollmentHistory(
      @PathVariable long courseId, @PathVariable long studentId) {
    return service.enrollmentHistory(courseId, studentId);
  }

  public record StudentInput(@Positive long studentId) {}

  public record WorkInput(@Positive long studentId, @NotBlank @Size(max = 20000) String content) {}

  public record GradeInput(
      @Positive long teacherId,
      @Min(0) @Max(100000) int score,
      @NotNull @Size(max = 5000) String feedback) {}

  public record AttemptInput(
      @Positive long studentId,
      @NotNull Map<@Positive Long, @NotNull Set<@Positive Long>> answers) {}

  public record TagInput(@NotNull Set<@Positive Long> tagIds) {}
}
