package ru.mephi.learning.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.Role;
import ru.mephi.learning.repository.UserRepository;
import ru.mephi.learning.service.UserService;
import ru.mephi.learning.web.UserDto;

@Component
@Order(100)
@RequiredArgsConstructor
public class BootstrapAdmin implements ApplicationRunner {
  private final UserRepository repository;
  private final UserService users;

  @Value("${BOOTSTRAP_ADMIN_EMAIL:}")
  private String email;

  @Value("${BOOTSTRAP_ADMIN_PASSWORD:}")
  private String password;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (email.isBlank() && password.isBlank()) {
      return;
    }
    if (email.isBlank() || password.isBlank()) {
      throw new IllegalArgumentException(
          "Set both BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD");
    }
    var existing = repository.findByEmailIgnoreCase(email);
    if (existing.isPresent()) {
      var user = existing.get();
      if (user.getRole() != Role.ADMIN) {
        throw new IllegalArgumentException("Bootstrap email belongs to a non-admin account");
      }
      if (user.getPasswordHash() == null) {
        users.update(
            user.getId(), new UserDto.Input(user.getName(), user.getEmail(), Role.ADMIN, password));
      }
    } else {
      users.create(new UserDto.Input("Администратор", email, Role.ADMIN, password));
    }
  }
}
