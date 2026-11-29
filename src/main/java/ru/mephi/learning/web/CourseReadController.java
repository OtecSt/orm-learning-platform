package ru.mephi.learning.web;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.learning.service.CourseReadService;

@RestController
@RequiredArgsConstructor
public class CourseReadController {
  private final CourseReadService service;

  @GetMapping("/api/courses/{id}/structure")
  public CourseReadService.CourseTree structure(@PathVariable long id) {
    return service.structure(id);
  }

  @GetMapping("/api/quizzes/{id}/paper")
  public CourseReadService.QuizPaper paper(@PathVariable long id) {
    return service.paper(id);
  }
}
