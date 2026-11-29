package ru.mephi.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.mephi.learning.entity.Role;
import ru.mephi.learning.service.AssignmentService;
import ru.mephi.learning.service.LearningService;
import ru.mephi.learning.service.UserService;
import ru.mephi.learning.web.AssignmentDto;
import ru.mephi.learning.web.UserDto;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class UpgradeIntegrationTest {
  @Container @ServiceConnection
  static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>("postgres:17-alpine").withInitScript("legacy-schema.sql");

  @Autowired LearningService learning;
  @Autowired UserService users;
  @Autowired AssignmentService assignments;
  @Autowired MockMvc mvc;

  @Test
  void originalEnrollmentSurvivesSchemaUpdateAndReactivation() {
    learning.unsubscribe(104, 101);
    var reactivated = learning.enroll(104, 101);
    assertThat(reactivated.enrolledAt()).isEqualTo(Instant.parse("2025-01-15T00:00:00Z"));
    assertThat(learning.enrollmentHistory(104, 101)).hasSize(2);
  }

  @Test
  void existingGradeIsPreservedAsPreviousValueOnFirstNewReview() {
    var work = learning.grade(109, 102, 90, "New review");
    assertThat(work.score()).isEqualTo(90);
    var changes = learning.gradeHistory(109);
    assertThat(changes).hasSize(1);
    assertThat(changes.get(0).previousScore()).isEqualTo(80);
    assertThat(changes.get(0).previousFeedback()).isEqualTo("Original review");
    assertThatThrownBy(
            () ->
                assignments.update(
                    107,
                    new AssignmentDto.Input(
                        106,
                        "Original task",
                        "Requirements",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        100)))
        .hasMessageContaining("frozen");
  }

  @Test
  void existingAccountRequiresPasswordProvisioningBeforeLogin() throws Exception {
    String email = "existing-student@example.test";
    String password = "new-account-password";
    assertThat(
            mvc.perform(get("/api/auth/me").with(httpBasic(email, password)))
                .andReturn()
                .getResponse()
                .getStatus())
        .isEqualTo(401);
    users.update(101, new UserDto.Input("Existing student", email, Role.STUDENT, password));
    var response =
        mvc.perform(get("/api/auth/me").with(httpBasic(email, password))).andReturn().getResponse();
    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(response.getContentAsString()).doesNotContain("password", "Hash");
  }
}
