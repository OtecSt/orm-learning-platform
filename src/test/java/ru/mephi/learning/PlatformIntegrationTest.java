package ru.mephi.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.mephi.learning.entity.Course;
import ru.mephi.learning.entity.CourseModule;
import ru.mephi.learning.entity.Lesson;
import ru.mephi.learning.repository.CourseRepository;
import ru.mephi.learning.service.CourseReadService;

@SpringBootTest(
    properties = {
      "spring.jpa.properties.hibernate.generate_statistics=true",
      "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=OFF"
    })
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
@Transactional
@org.springframework.security.test.context.support.WithMockUser(roles = "ADMIN")
class PlatformIntegrationTest {
  @Container @ServiceConnection
  static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired EntityManager entityManager;
  @Autowired CourseRepository courses;
  @Autowired CourseReadService courseRead;
  @Autowired PlatformTransactionManager transactions;

  long teacher;
  long student;
  long category;
  long course;
  long module;
  long lesson;
  long assignment;
  long quiz;
  long question;
  long correctOption;
  long wrongOption;

  @BeforeEach
  void setup() throws Exception {
    teacher =
        create(
            "users",
            Map.of(
                "name",
                "Teacher",
                "email",
                UUID.randomUUID() + "@example.test",
                "role",
                "TEACHER"));
    student =
        create(
            "users",
            Map.of(
                "name",
                "Student",
                "email",
                UUID.randomUUID() + "@example.test",
                "role",
                "STUDENT"));
    category = create("categories", Map.of("name", UUID.randomUUID().toString()));
    course = create("courses", courseInput());
    module = create("modules", Map.of("courseId", course, "title", "Module", "orderIndex", 1));
    lesson = create("lessons", lessonInput());
    assignment = create("assignments", assignmentInput());
    quiz = create("quizzes", Map.of("moduleId", module, "title", "Quiz"));
    question =
        create("questions", Map.of("quizId", quiz, "text", "Question", "type", "SINGLE_CHOICE"));
    correctOption =
        create(
            "answer-options", Map.of("questionId", question, "text", "Correct", "correct", true));
    wrongOption =
        create("answer-options", Map.of("questionId", question, "text", "Wrong", "correct", false));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "users",
        "profiles",
        "categories",
        "tags",
        "courses",
        "modules",
        "lessons",
        "assignments",
        "quizzes",
        "questions",
        "answer-options",
        "reviews"
      })
  void crudRoundTrip(String resource) throws Exception {
    ObjectNode input =
        switch (resource) {
          case "users" ->
              node(
                  Map.of(
                      "name",
                      "User",
                      "email",
                      UUID.randomUUID() + "@example.test",
                      "role",
                      "STUDENT"));
          case "profiles" -> node(Map.of("userId", student, "bio", "Biography", "avatarUrl", ""));
          case "categories", "tags" -> node(Map.of("name", UUID.randomUUID().toString()));
          case "courses" -> node(courseInput());
          case "modules" ->
              node(Map.of("courseId", course, "title", "Second module", "orderIndex", 2));
          case "lessons" ->
              node(
                  Map.of(
                      "moduleId",
                      module,
                      "title",
                      "Second lesson",
                      "content",
                      "Text",
                      "videoUrl",
                      "",
                      "orderIndex",
                      2));
          case "assignments" -> node(assignmentInput());
          case "quizzes" -> {
            long second =
                create("modules", Map.of("courseId", course, "title", "Second", "orderIndex", 2));
            yield node(Map.of("moduleId", second, "title", "Second quiz"));
          }
          case "questions" ->
              node(Map.of("quizId", quiz, "text", "Another question", "type", "MULTIPLE_CHOICE"));
          case "answer-options" ->
              node(Map.of("questionId", question, "text", "Another option", "correct", false));
          case "reviews" -> {
            enroll();
            yield node(
                Map.of("studentId", student, "courseId", course, "rating", 4, "comment", "Review"));
          }
          default -> throw new IllegalArgumentException(resource);
        };
    long id = create(resource, input);
    entityManager.flush();
    entityManager.clear();
    assertThat(call("GET", "/api/" + resource + "/" + id, null, 200).get("id").asLong())
        .isEqualTo(id);
    String field =
        switch (resource) {
          case "users", "categories", "tags" -> "name";
          case "profiles" -> "bio";
          case "questions", "answer-options" -> "text";
          case "reviews" -> "comment";
          default -> "title";
        };
    input.put(field, "Updated");
    call("PUT", "/api/" + resource + "/" + id, input, 200);
    entityManager.flush();
    entityManager.clear();
    assertThat(call("GET", "/api/" + resource + "/" + id, null, 200).get(field).asText())
        .isEqualTo("Updated");
    call("DELETE", "/api/" + resource + "/" + id, null, 204);
    entityManager.flush();
    entityManager.clear();
    call("GET", "/api/" + resource + "/" + id, null, 404);
  }

  @Test
  void enrollmentRejectsDuplicatesAndSupportsReactivation() throws Exception {
    enroll();
    call("POST", "/api/courses/" + course + "/enrollments", Map.of("studentId", student), 409);
    assertThat(call("GET", "/api/users/" + student + "/enrollments", null, 200).size())
        .isEqualTo(1);
    assertThat(call("GET", "/api/courses/" + course + "/enrollments", null, 200).size())
        .isEqualTo(1);
    call("DELETE", "/api/courses/" + course + "/enrollments/" + student, null, 204);
    enroll();
  }

  @Test
  void homeworkIsUniqueAndTeacherGradesIt() throws Exception {
    enroll();
    JsonNode work =
        call(
            "POST",
            "/api/assignments/" + assignment + "/submissions",
            Map.of("studentId", student, "content", "My solution"),
            201);
    assertThat(work.get("late").asBoolean()).isTrue();
    call(
        "POST",
        "/api/assignments/" + assignment + "/submissions",
        Map.of("studentId", student, "content", "Second solution"),
        409);
    long id = work.get("id").asLong();
    call(
        "PUT",
        "/api/submissions/" + id + "/grade",
        Map.of("teacherId", student, "score", 90, "feedback", "Wrong actor"),
        403);
    call(
        "PUT",
        "/api/submissions/" + id + "/grade",
        Map.of("teacherId", teacher, "score", 101, "feedback", "Too high"),
        400);
    call(
        "PUT",
        "/api/submissions/" + id + "/grade",
        Map.of("teacherId", teacher, "score", 90, "feedback", "Accepted"),
        200);
    entityManager.flush();
    entityManager.clear();
    assertThat(
            call("GET", "/api/users/" + student + "/submissions", null, 200)
                .get(0)
                .get("score")
                .asInt())
        .isEqualTo(90);
    assertThat(call("GET", "/api/assignments/" + assignment + "/submissions", null, 200).size())
        .isEqualTo(1);
  }

  @Test
  void missingEnrollmentPreventsSubmissionAndQuizAttempt() throws Exception {
    call(
        "POST",
        "/api/assignments/" + assignment + "/submissions",
        Map.of("studentId", student, "content", "Work"),
        403);
    call("POST", "/api/quizzes/" + quiz + "/attempts", attempt(correctOption), 403);
  }

  @Test
  void quizScoresAttemptsAndFreezesItsContent() throws Exception {
    enroll();
    JsonNode first =
        call("POST", "/api/quizzes/" + quiz + "/attempts", attempt(correctOption), 201);
    assertThat(first.get("score").asDouble()).isEqualTo(100);
    assertThat(
            call("POST", "/api/quizzes/" + quiz + "/attempts", attempt(wrongOption), 201)
                .get("score")
                .asDouble())
        .isZero();
    entityManager.flush();
    entityManager.clear();
    assertThat(call("GET", "/api/users/" + student + "/quiz-results", null, 200).size())
        .isEqualTo(2);
    assertThat(call("GET", "/api/quizzes/" + quiz + "/attempts", null, 200).size()).isEqualTo(2);
    call(
        "PUT",
        "/api/answer-options/" + correctOption,
        Map.of("questionId", question, "text", "Changed", "correct", false),
        409);
    call(
        "POST",
        "/api/questions",
        Map.of("quizId", quiz, "text", "Late question", "type", "SINGLE_CHOICE"),
        409);
    assertThat(call("GET", "/api/quizzes/" + quiz + "/paper", null, 200).toString())
        .doesNotContain("\"correct\":");
  }

  @Test
  void foreignQuestionAndInvalidOptionsAreRejected() throws Exception {
    enroll();
    call("POST", "/api/quizzes/" + quiz + "/attempts", attempt(Long.MAX_VALUE), 400);
    call(
        "POST",
        "/api/quizzes/" + quiz + "/attempts",
        Map.of("studentId", student, "answers", Map.of("999999", Set.of(correctOption))),
        400);
  }

  @Test
  void manyToManyTagsSurviveCourseDeletion() throws Exception {
    long tag = create("tags", Map.of("name", UUID.randomUUID().toString()));
    long emptyCourse = create("courses", courseInput());
    call("PUT", "/api/courses/" + emptyCourse + "/tags", Map.of("tagIds", Set.of(tag)), 204);
    assertThat(
            call("GET", "/api/courses/" + emptyCourse + "/structure", null, 200)
                .get("tagIds")
                .get(0)
                .asLong())
        .isEqualTo(tag);
    call("DELETE", "/api/courses/" + emptyCourse, null, 204);
    call("GET", "/api/tags/" + tag, null, 200);
  }

  @Test
  void courseCannotBeDeletedWhenEnrolledStudentsExist() throws Exception {
    enroll();
    call("DELETE", "/api/courses/" + course, null, 409);
  }

  @Test
  void invalidInputAndMissingResourceHaveUsefulStatuses() throws Exception {
    call("POST", "/api/users", Map.of("name", "", "email", "invalid", "role", "STUDENT"), 400);
    call("GET", "/api/courses/999999", null, 404);
    ObjectNode invalidCourse = node(courseInput());
    invalidCourse.put("teacherId", student);
    call("POST", "/api/courses", invalidCourse, 400);
  }

  @Test
  void cascadePersistsAndRemovesCourseStructure() {
    Course parent = courses.findById(course).orElseThrow();
    CourseModule child = new CourseModule();
    child.setTitle("Cascade module");
    child.setOrderIndex(3);
    Lesson nested = new Lesson();
    nested.setTitle("Nested");
    nested.setContent("Content");
    nested.setVideoUrl("");
    nested.setOrderIndex(1);
    child.addLesson(nested);
    parent.addModule(child);
    entityManager.persist(parent);
    entityManager.flush();
    Long nestedId = nested.getId();
    entityManager.flush();
    entityManager.clear();
    assertThat(entityManager.find(Lesson.class, nestedId)).isNotNull();
    courses.deleteById(course);
    courses.flush();
    entityManager.flush();
    entityManager.clear();
    assertThat(entityManager.find(Lesson.class, nestedId)).isNull();
  }

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void lazyLoadingFailsOutsideSessionButDtoStructureWorks() {
    TransactionTemplate transaction = new TransactionTemplate(transactions);
    Course detached = transaction.execute(status -> courses.findById(course).orElseThrow());
    assertThatThrownBy(() -> detached.getModules().size())
        .isInstanceOf(LazyInitializationException.class);
    var tree = courseRead.structure(course);
    assertThat(tree.modules()).hasSize(1);
    assertThat(tree.modules().get(0).lessons()).hasSize(1);
  }

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void simultaneousEnrollmentCreatesOneRecord() throws Exception {
    try (var executor = Executors.newFixedThreadPool(2)) {
      var start = new CountDownLatch(1);
      java.util.concurrent.Callable<Integer> request =
          () -> {
            start.await(5, TimeUnit.SECONDS);
            return mvc.perform(
                    MockMvcRequestBuilders.post("/api/courses/" + course + "/enrollments")
                        .with(
                            org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("worker")
                                .roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("studentId", student))))
                .andReturn()
                .getResponse()
                .getStatus();
          };
      var first = executor.submit(request);
      var second = executor.submit(request);
      start.countDown();
      assertThat(
              java.util.List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
          .containsExactlyInAnyOrder(201, 409);
    }
  }

  @Test
  void schemaContainsSeventeenEntities() {
    assertThat(entityManager.getMetamodel().getEntities()).hasSize(17);
  }

  @Test
  void reactivationPreservesOriginalEnrollmentDateAndRecordsEvents() throws Exception {
    var first =
        call("POST", "/api/courses/" + course + "/enrollments", Map.of("studentId", student), 201);
    call("DELETE", "/api/courses/" + course + "/enrollments/" + student, null, 204);
    var restored =
        call("POST", "/api/courses/" + course + "/enrollments", Map.of("studentId", student), 201);
    assertThat(restored.get("enrolledAt")).isEqualTo(first.get("enrolledAt"));
    assertThat(restored.get("id")).isEqualTo(first.get("id"));
    var events =
        call("GET", "/api/courses/" + course + "/enrollments/" + student + "/history", null, 200);
    assertThat(events.size()).isEqualTo(3);
    assertThat(events.get(0).get("status").asText()).isEqualTo("ACTIVE");
    assertThat(events.get(1).get("status").asText()).isEqualTo("CANCELLED");
    assertThat(events.get(2).get("status").asText()).isEqualTo("ACTIVE");
  }

  @Test
  void assignmentTermsCannotChangeAfterSubmission() throws Exception {
    enroll();
    call(
        "POST",
        "/api/assignments/" + assignment + "/submissions",
        Map.of("studentId", student, "content", "Work"),
        201);
    var before = call("GET", "/api/assignments/" + assignment, null, 200);
    var changed = node(assignmentInput());
    changed.put("maxScore", 200);
    call("PUT", "/api/assignments/" + assignment, changed, 409);
    changed = node(assignmentInput());
    changed.put("dueDate", "2040-01-01T00:00:00Z");
    call("PUT", "/api/assignments/" + assignment, changed, 409);
    assertThat(call("GET", "/api/assignments/" + assignment, null, 200)).isEqualTo(before);
  }

  @Test
  void regradingPreservesOldGradeAndFeedback() throws Exception {
    enroll();
    long work =
        create(
            "assignments/" + assignment + "/submissions",
            Map.of("studentId", student, "content", "Work"));
    call(
        "PUT",
        "/api/submissions/" + work + "/grade",
        Map.of("teacherId", teacher, "score", 80, "feedback", "First review"),
        200);
    call(
        "PUT",
        "/api/submissions/" + work + "/grade",
        Map.of("teacherId", teacher, "score", 95, "feedback", "Rechecked"),
        200);
    var history = call("GET", "/api/submissions/" + work + "/grade-history", null, 200);
    assertThat(history.size()).isEqualTo(2);
    assertThat(history.get(0).get("previousScore").isNull()).isTrue();
    assertThat(history.get(1).get("previousScore").asInt()).isEqualTo(80);
    assertThat(history.get(1).get("previousFeedback").asText()).isEqualTo("First review");
    assertThat(history.get(1).get("score").asInt()).isEqualTo(95);
  }

  @Test
  void quizPaperLoadsOptionsWithoutAQueryPerQuestion() throws Exception {
    for (int index = 0; index < 12; index++) {
      long extraQuestion =
          create(
              "questions",
              Map.of("quizId", quiz, "text", "Question " + index, "type", "SINGLE_CHOICE"));
      create("answer-options", Map.of("questionId", extraQuestion, "text", "Yes", "correct", true));
      create("answer-options", Map.of("questionId", extraQuestion, "text", "No", "correct", false));
    }
    entityManager.flush();
    entityManager.clear();
    var statistics =
        entityManager
            .getEntityManagerFactory()
            .unwrap(org.hibernate.SessionFactory.class)
            .getStatistics();
    statistics.clear();
    var paper = courseRead.paper(quiz);
    assertThat(paper.questions()).hasSize(13);
    assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(4);
  }

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void concurrentSubmissionsCreateOneWork() throws Exception {
    enroll();
    try (var executor = Executors.newFixedThreadPool(2)) {
      var start = new CountDownLatch(1);
      java.util.concurrent.Callable<Integer> request =
          () -> {
            start.await(5, TimeUnit.SECONDS);
            return mvc.perform(
                    MockMvcRequestBuilders.post("/api/assignments/" + assignment + "/submissions")
                        .with(
                            org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("worker")
                                .roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            json.writeValueAsBytes(
                                Map.of("studentId", student, "content", "Work"))))
                .andReturn()
                .getResponse()
                .getStatus();
          };
      var first = executor.submit(request);
      var second = executor.submit(request);
      start.countDown();
      assertThat(
              java.util.List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
          .containsExactlyInAnyOrder(201, 409);
    }
    assertThat(call("GET", "/api/assignments/" + assignment + "/submissions", null, 200).size())
        .isEqualTo(1);
  }

  @Test
  void accountsAuthenticateAndCannotImpersonateAnotherStudent() throws Exception {
    String email = UUID.randomUUID() + "@example.test";
    String password = UUID.randomUUID().toString();
    var registration =
        mvc.perform(
                MockMvcRequestBuilders.post("/api/auth/register")
                    .with(
                        org.springframework.security.test.web.servlet.request
                            .SecurityMockMvcRequestPostProcessors.anonymous())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        json.writeValueAsBytes(
                            Map.of(
                                "name",
                                "Student",
                                "email",
                                email,
                                "password",
                                password,
                                "role",
                                "ADMIN"))))
            .andReturn()
            .getResponse();
    assertThat(registration.getStatus()).isEqualTo(201);
    assertThat(json.readTree(registration.getContentAsString()).get("role").asText())
        .isEqualTo("STUDENT");

    var basic =
        org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
            .httpBasic(email, password);
    var authenticated =
        mvc.perform(MockMvcRequestBuilders.get("/api/auth/me").with(basic))
            .andReturn()
            .getResponse();
    assertThat(authenticated.getStatus()).isEqualTo(200);
    assertThat(authenticated.getContentAsString()).doesNotContain("password", "Hash");
    assertThat(
            mvc.perform(
                    MockMvcRequestBuilders.get("/api/users/" + student + "/submissions")
                        .with(basic))
                .andReturn()
                .getResponse()
                .getStatus())
        .isEqualTo(403);
    assertThat(
            mvc.perform(
                    MockMvcRequestBuilders.post("/api/courses/" + course + "/enrollments")
                        .with(basic)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("studentId", student))))
                .andReturn()
                .getResponse()
                .getStatus())
        .isEqualTo(403);
    assertThat(
            mvc.perform(
                    MockMvcRequestBuilders.get("/api/auth/me")
                        .with(
                            org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.httpBasic(
                                email, "wrong-password")))
                .andReturn()
                .getResponse()
                .getStatus())
        .isEqualTo(401);
  }

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void concurrentGradesPreserveTheWholeSequence() throws Exception {
    enroll();
    long work =
        create(
            "assignments/" + assignment + "/submissions",
            Map.of("studentId", student, "content", "Work"));
    try (var executor = Executors.newFixedThreadPool(2)) {
      var start = new CountDownLatch(1);
      java.util.function.IntFunction<java.util.concurrent.Callable<Integer>> request =
          score ->
              () -> {
                start.await(5, TimeUnit.SECONDS);
                return mvc.perform(
                        MockMvcRequestBuilders.put("/api/submissions/" + work + "/grade")
                            .with(
                                org.springframework.security.test.web.servlet.request
                                    .SecurityMockMvcRequestPostProcessors.user("worker")
                                    .roles("ADMIN"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(
                                json.writeValueAsBytes(
                                    Map.of(
                                        "teacherId",
                                        teacher,
                                        "score",
                                        score,
                                        "feedback",
                                        "Review " + score))))
                    .andReturn()
                    .getResponse()
                    .getStatus();
              };
      var first = executor.submit(request.apply(80));
      var second = executor.submit(request.apply(95));
      start.countDown();
      assertThat(first.get(10, TimeUnit.SECONDS)).isEqualTo(200);
      assertThat(second.get(10, TimeUnit.SECONDS)).isEqualTo(200);
    }
    var history = call("GET", "/api/submissions/" + work + "/grade-history", null, 200);
    assertThat(history.size()).isEqualTo(2);
    assertThat(history.get(1).get("previousScore")).isEqualTo(history.get(0).get("score"));
    var workList = call("GET", "/api/assignments/" + assignment + "/submissions", null, 200);
    assertThat(workList.get(0).get("score")).isEqualTo(history.get(1).get("score"));
  }

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void editingAnOptionDuringQuizAttemptKeepsAConsistentResult() throws Exception {
    enroll();
    try (var executor = Executors.newFixedThreadPool(2)) {
      var start = new CountDownLatch(1);
      var first =
          executor.submit(
              () -> {
                start.await(5, TimeUnit.SECONDS);
                return mvc.perform(
                        MockMvcRequestBuilders.post("/api/quizzes/" + quiz + "/attempts")
                            .with(
                                org.springframework.security.test.web.servlet.request
                                    .SecurityMockMvcRequestPostProcessors.user("worker")
                                    .roles("ADMIN"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsBytes(attempt(correctOption))))
                    .andReturn()
                    .getResponse()
                    .getStatus();
              });
      var second =
          executor.submit(
              () -> {
                start.await(5, TimeUnit.SECONDS);
                return mvc.perform(
                        MockMvcRequestBuilders.put("/api/answer-options/" + correctOption)
                            .with(
                                org.springframework.security.test.web.servlet.request
                                    .SecurityMockMvcRequestPostProcessors.user("worker")
                                    .roles("ADMIN"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(
                                json.writeValueAsBytes(
                                    Map.of(
                                        "questionId",
                                        question,
                                        "text",
                                        "Clarified",
                                        "correct",
                                        true))))
                    .andReturn()
                    .getResponse()
                    .getStatus();
              });
      start.countDown();
      assertThat(first.get(10, TimeUnit.SECONDS)).isEqualTo(201);
      assertThat(second.get(10, TimeUnit.SECONDS)).isIn(200, 409);
    }
    var result = call("GET", "/api/quizzes/" + quiz + "/attempts", null, 200);
    assertThat(result.size()).isEqualTo(1);
    assertThat(result.get(0).get("score").asInt()).isEqualTo(100);
  }

  private void enroll() throws Exception {
    call("POST", "/api/courses/" + course + "/enrollments", Map.of("studentId", student), 201);
  }

  private Map<String, Object> attempt(long option) {
    return Map.of("studentId", student, "answers", Map.of(Long.toString(question), Set.of(option)));
  }

  private Map<String, Object> courseInput() {
    return Map.of(
        "title",
        "Hibernate",
        "description",
        "Course",
        "categoryId",
        category,
        "teacherId",
        teacher,
        "startDate",
        "2030-01-01");
  }

  private Map<String, Object> lessonInput() {
    return Map.of(
        "moduleId",
        module,
        "title",
        "Lesson",
        "content",
        "Content",
        "videoUrl",
        "",
        "orderIndex",
        1);
  }

  private Map<String, Object> assignmentInput() {
    return Map.of(
        "lessonId",
        lesson,
        "title",
        "Assignment",
        "description",
        "Task",
        "dueDate",
        Instant.now().minusSeconds(60).toString(),
        "maxScore",
        100);
  }

  private ObjectNode node(Object value) {
    return json.valueToTree(value);
  }

  private long create(String resource, Object input) throws Exception {
    return call("POST", "/api/" + resource, input, 201).get("id").asLong();
  }

  private JsonNode call(String method, String path, Object input, int expected) throws Exception {
    var request =
        MockMvcRequestBuilders.request(org.springframework.http.HttpMethod.valueOf(method), path);
    if (input != null) {
      request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(input));
    }
    var response = mvc.perform(request).andReturn().getResponse();
    assertThat(response.getStatus())
        .as("%s %s: %s", method, path, response.getContentAsString())
        .isEqualTo(expected);
    String body = response.getContentAsString();
    return body.isBlank() ? json.nullNode() : json.readTree(body);
  }
}
