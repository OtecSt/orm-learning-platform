package ru.mephi.learning.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.learning.entity.Role;
import ru.mephi.learning.repository.UserRepository;
import ru.mephi.learning.service.UserService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
  private final UserService users;
  private final UserRepository repository;

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  public UserDto.View register(@Valid @RequestBody Registration input) {
    return users.create(
        new UserDto.Input(input.name(), input.email(), Role.STUDENT, input.password()));
  }

  @GetMapping("/me")
  public UserDto.View me(Authentication authentication) {
    return repository
        .findById(Long.valueOf(authentication.getName()))
        .map(UserDto::view)
        .orElseThrow();
  }

  public record Registration(
      @NotBlank @Size(max = 255) String name,
      @NotBlank @Email @Size(max = 255) String email,
      @NotBlank @Size(min = 12, max = 72) String password) {}
}
