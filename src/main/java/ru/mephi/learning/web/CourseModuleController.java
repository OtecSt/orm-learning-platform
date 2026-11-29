package ru.mephi.learning.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.learning.service.CourseModuleService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/modules")
public class CourseModuleController {
  private final CourseModuleService service;

  @GetMapping
  public Page<CourseModuleDto.View> list(@PageableDefault(size = 20) Pageable page) {
    return service.list(page);
  }

  @GetMapping("/{id}")
  public CourseModuleDto.View get(@PathVariable long id) {
    return service.get(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public CourseModuleDto.View create(@Valid @RequestBody CourseModuleDto.Input input) {
    return service.create(input);
  }

  @PutMapping("/{id}")
  public CourseModuleDto.View update(
      @PathVariable long id, @Valid @RequestBody CourseModuleDto.Input input) {
    return service.update(id, input);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    service.delete(id);
  }
}
