package ru.mephi.learning.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.AnswerOption;
import ru.mephi.learning.entity.Assignment;
import ru.mephi.learning.entity.Course;
import ru.mephi.learning.entity.Enrollment;
import ru.mephi.learning.entity.EnrollmentEvent;
import ru.mephi.learning.entity.EnrollmentStatus;
import ru.mephi.learning.entity.GradeChange;
import ru.mephi.learning.entity.Question;
import ru.mephi.learning.entity.QuestionType;
import ru.mephi.learning.entity.Quiz;
import ru.mephi.learning.entity.QuizSubmission;
import ru.mephi.learning.entity.Role;
import ru.mephi.learning.entity.Submission;
import ru.mephi.learning.entity.Tag;
import ru.mephi.learning.entity.User;
import ru.mephi.learning.repository.EnrollmentEventRepository;
import ru.mephi.learning.repository.EnrollmentRepository;
import ru.mephi.learning.repository.GradeChangeRepository;
import ru.mephi.learning.repository.QuizSubmissionRepository;
import ru.mephi.learning.repository.SubmissionRepository;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class LearningService {
  private final References references;
  private final ru.mephi.learning.repository.QuestionRepository questions;
  private final EnrollmentRepository enrollments;
  private final SubmissionRepository submissions;
  private final QuizSubmissionRepository results;
  private final QuizScoring scoring;
  private final EnrollmentEventRepository enrollmentEvents;
  private final GradeChangeRepository gradeChanges;

  public EnrollmentView enroll(long courseId, long studentId) {
    Course course = references.lock(Course.class, courseId);
    User student = student(studentId);
    Enrollment enrollment =
        enrollments.findByCourseIdAndStudentId(courseId, studentId).orElse(null);
    if (enrollment != null && enrollment.getStatus() != EnrollmentStatus.CANCELLED) {
      throw ApiFailure.conflict("Student is already enrolled");
    }
    if (enrollment == null) {
      enrollment = new Enrollment();
      enrollment.setCourse(course);
      enrollment.setStudent(student);
      enrollment.setEnrolledAt(Instant.now());
    }
    enrollment.setLastActivatedAt(Instant.now());
    enrollment.setStatus(EnrollmentStatus.ACTIVE);
    log.info("student_enrolled courseId={} studentId={}", courseId, studentId);
    enrollments.saveAndFlush(enrollment);
    recordEnrollment(enrollment);
    return enrollmentView(enrollment);
  }

  public void unsubscribe(long courseId, long studentId) {
    references.lock(Course.class, courseId);
    Enrollment enrollment =
        enrollments
            .findByCourseIdAndStudentId(courseId, studentId)
            .orElseThrow(() -> ApiFailure.conflict("Student is not enrolled"));
    if (enrollment.getStatus() == EnrollmentStatus.CANCELLED) {
      return;
    }
    enrollment.setStatus(EnrollmentStatus.CANCELLED);
    recordEnrollment(enrollment);
    log.info("student_unsubscribed courseId={} studentId={}", courseId, studentId);
  }

  @Transactional(readOnly = true)
  public List<EnrollmentView> studentCourses(long studentId) {
    student(studentId);
    return enrollments.findByStudentId(studentId).stream().map(this::enrollmentView).toList();
  }

  @Transactional(readOnly = true)
  public List<EnrollmentView> courseStudents(long courseId) {
    references.get(Course.class, courseId);
    return enrollments.findByCourseId(courseId).stream().map(this::enrollmentView).toList();
  }

  public SubmissionView submit(long assignmentId, long studentId, String content) {
    Assignment assignment = references.lock(Assignment.class, assignmentId);
    long courseId = assignment.getLesson().getModule().getCourse().getId();
    activeEnrollment(courseId, studentId);
    if (submissions.existsByAssignmentIdAndStudentId(assignmentId, studentId)) {
      throw ApiFailure.conflict("Only one submission per assignment is allowed");
    }
    Submission submission = new Submission();
    submission.setAssignment(assignment);
    submission.setStudent(student(studentId));
    submission.setContent(content);
    submission.setSubmittedAt(Instant.now());
    submission.setLate(submission.getSubmittedAt().isAfter(assignment.getDueDate()));
    log.info("work_submitted assignmentId={} studentId={}", assignmentId, studentId);
    return submissionView(submissions.saveAndFlush(submission));
  }

  public SubmissionView grade(long submissionId, long teacherId, int score, String feedback) {
    Submission submission = references.lock(Submission.class, submissionId);
    Assignment assignment = submission.getAssignment();
    references.lock(Assignment.class, assignment.getId());
    User teacher = references.get(User.class, teacherId);
    if (teacher.getRole() != Role.TEACHER
        || !assignment.getLesson().getModule().getCourse().getTeacher().getId().equals(teacherId)) {
      throw ApiFailure.forbidden("Only the course teacher can grade this work");
    }
    if (score < 0 || score > assignment.getMaxScore()) {
      throw ApiFailure.invalid("Grade must be between zero and the assignment maximum");
    }
    GradeChange change = new GradeChange();
    change.setSubmission(submission);
    change.setTeacher(teacher);
    var authentication =
        org.springframework.security.core.context.SecurityContextHolder.getContext()
            .getAuthentication();
    Long actorId = teacherId;
    if (authentication != null && authentication.getName().matches("[0-9]+")) {
      actorId = Long.valueOf(authentication.getName());
    }
    change.setActorId(actorId);
    change.setChangedAt(Instant.now());
    change.setPreviousScore(submission.getScore());
    change.setPreviousFeedback(submission.getFeedback());
    change.setScore(score);
    change.setFeedback(feedback);
    gradeChanges.save(change);
    submission.setScore(score);
    submission.setFeedback(feedback);
    log.info("work_graded submissionId={} teacherId={} score={}", submissionId, teacherId, score);
    return submissionView(submission);
  }

  @Transactional(readOnly = true)
  public List<SubmissionView> studentWork(long studentId) {
    student(studentId);
    return submissions.findByStudentId(studentId).stream().map(this::submissionView).toList();
  }

  @Transactional(readOnly = true)
  public List<SubmissionView> assignmentWork(long assignmentId) {
    references.get(Assignment.class, assignmentId);
    return submissions.findByAssignmentId(assignmentId).stream().map(this::submissionView).toList();
  }

  public QuizResult takeQuiz(long quizId, long studentId, Map<Long, Set<Long>> answers) {
    Quiz quiz = references.lock(Quiz.class, quizId);
    activeEnrollment(quiz.getModule().getCourse().getId(), studentId);
    Map<Long, Set<Long>> expected = new HashMap<>();
    for (Question question : questions.findPaper(quizId)) {
      Set<Long> correct = new HashSet<>();
      Set<Long> allowed = new HashSet<>();
      for (AnswerOption option : question.getOptions()) {
        allowed.add(option.getId());
        if (option.isCorrect()) {
          correct.add(option.getId());
        }
      }
      if (allowed.size() < 2
          || correct.isEmpty()
          || question.getType() == QuestionType.SINGLE_CHOICE && correct.size() != 1) {
        throw ApiFailure.conflict("Quiz has an incomplete question");
      }
      Set<Long> selected = answers.getOrDefault(question.getId(), Set.of());
      if (!allowed.containsAll(selected)
          || question.getType() == QuestionType.SINGLE_CHOICE && selected.size() > 1) {
        throw ApiFailure.invalid("Invalid options for question " + question.getId());
      }
      expected.put(question.getId(), correct);
    }
    QuizScoring.Result score = scoring.score(expected, answers);
    QuizSubmission result = new QuizSubmission();
    result.setQuiz(quiz);
    result.setStudent(student(studentId));
    result.setTakenAt(Instant.now());
    result.setCorrectAnswers(score.correctAnswers());
    result.setTotalQuestions(score.totalQuestions());
    result.setScore(score.percentage());
    log.info("quiz_taken quizId={} studentId={} score={}", quizId, studentId, score.percentage());
    return resultView(results.saveAndFlush(result));
  }

  @Transactional(readOnly = true)
  public List<QuizResult> studentResults(long studentId) {
    student(studentId);
    return results.findByStudentId(studentId).stream().map(this::resultView).toList();
  }

  @Transactional(readOnly = true)
  public List<QuizResult> quizResults(long quizId) {
    references.get(Quiz.class, quizId);
    return results.findByQuizId(quizId).stream().map(this::resultView).toList();
  }

  public void setTags(long courseId, Set<Long> tagIds) {
    Course course = references.lock(Course.class, courseId);
    Set<Tag> tags = new HashSet<>();
    for (long tagId : tagIds) {
      tags.add(references.get(Tag.class, tagId));
    }
    course.setTags(tags);
  }

  @Transactional(readOnly = true)
  public List<GradeHistory> gradeHistory(long id) {
    references.get(Submission.class, id);
    return gradeChanges.findBySubmissionIdOrderByIdAsc(id).stream()
        .map(
            change ->
                new GradeHistory(
                    change.getId(),
                    change.getTeacher().getId(),
                    change.getActorId(),
                    change.getChangedAt(),
                    change.getPreviousScore(),
                    change.getPreviousFeedback(),
                    change.getScore(),
                    change.getFeedback()))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<EnrollmentHistory> enrollmentHistory(long courseId, long studentId) {
    var enrollment =
        enrollments
            .findHistory(courseId, studentId)
            .orElseThrow(() -> ApiFailure.invalid("Enrollment not found"));
    return enrollmentEvents.findByEnrollmentIdOrderByIdAsc(enrollment.getId()).stream()
        .map(event -> new EnrollmentHistory(event.getOccurredAt(), event.getStatus()))
        .toList();
  }

  private void recordEnrollment(Enrollment enrollment) {
    EnrollmentEvent event = new EnrollmentEvent();
    event.setEnrollment(enrollment);
    event.setOccurredAt(Instant.now());
    event.setStatus(enrollment.getStatus());
    enrollmentEvents.save(event);
  }

  public record GradeHistory(
      long id,
      long teacherId,
      Long actorId,
      Instant changedAt,
      Integer previousScore,
      String previousFeedback,
      int score,
      String feedback) {}

  public record EnrollmentHistory(Instant occurredAt, EnrollmentStatus status) {}

  private User student(long id) {
    User student = references.get(User.class, id);
    if (student.getRole() != Role.STUDENT) {
      throw ApiFailure.invalid("User must have the STUDENT role");
    }
    return student;
  }

  private void activeEnrollment(long courseId, long studentId) {
    student(studentId);
    Enrollment enrollment =
        enrollments
            .findByCourseIdAndStudentId(courseId, studentId)
            .orElseThrow(() -> ApiFailure.forbidden("Student is not enrolled in this course"));
    if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
      throw ApiFailure.forbidden("Enrollment is not active");
    }
  }

  private EnrollmentView enrollmentView(Enrollment enrollment) {
    return new EnrollmentView(
        enrollment.getId(),
        enrollment.getStudent().getId(),
        enrollment.getCourse().getId(),
        enrollment.getStatus(),
        enrollment.getEnrolledAt(),
        enrollment.getLastActivatedAt() == null
            ? enrollment.getEnrolledAt()
            : enrollment.getLastActivatedAt());
  }

  private SubmissionView submissionView(Submission submission) {
    return new SubmissionView(
        submission.getId(),
        submission.getStudent().getId(),
        submission.getAssignment().getId(),
        submission.getContent(),
        submission.isLate(),
        submission.getSubmittedAt(),
        submission.getScore(),
        submission.getFeedback());
  }

  private QuizResult resultView(QuizSubmission result) {
    return new QuizResult(
        result.getId(),
        result.getStudent().getId(),
        result.getQuiz().getId(),
        result.getCorrectAnswers(),
        result.getTotalQuestions(),
        result.getScore(),
        result.getTakenAt());
  }

  public record EnrollmentView(
      long id,
      long studentId,
      long courseId,
      EnrollmentStatus status,
      Instant enrolledAt,
      Instant lastActivatedAt) {}

  public record SubmissionView(
      long id,
      long studentId,
      long assignmentId,
      String content,
      boolean late,
      Instant submittedAt,
      Integer score,
      String feedback) {}

  public record QuizResult(
      long id,
      long studentId,
      long quizId,
      int correctAnswers,
      int totalQuestions,
      double score,
      Instant takenAt) {}
}
