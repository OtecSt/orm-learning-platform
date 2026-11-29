package ru.mephi.learning.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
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
import ru.mephi.learning.service.UserService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {
  private final UserService service;

  @GetMapping
  @PreAuthorize("hasRole('ADMIN')")
  public Page<UserDto.View> list(@PageableDefault(size = 20) Pageable page) {
    return service.list(page);
  }

  @GetMapping("/{id}")
  @PreAuthorize("@access.self(#id)")
  public UserDto.View get(@PathVariable long id) {
    return service.get(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('ADMIN')")
  public UserDto.View create(@Valid @RequestBody UserDto.Input input) {
    return service.create(input);
  }

  @PutMapping("/{id}")
  @PreAuthorize("@access.self(#id)")
  public UserDto.View update(@PathVariable long id, @Valid @RequestBody UserDto.Input input) {
    return service.update(id, input);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("hasRole('ADMIN')")
  public void delete(@PathVariable long id) {
    service.delete(id);
  }
}
