package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.Category;
import ru.mephi.learning.entity.Course;
import ru.mephi.learning.entity.User;
import ru.mephi.learning.repository.CourseRepository;
import ru.mephi.learning.web.CourseDto;

@Service
@RequiredArgsConstructor
@Transactional
public class CourseService {
  private final CourseRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<CourseDto.View> list(Pageable page) {
    return repository.findAll(page).map(CourseDto::view);
  }

  @Transactional(readOnly = true)
  public CourseDto.View get(long id) {
    return CourseDto.view(references.get(Course.class, id));
  }

  public CourseDto.View create(CourseDto.Input input) {
    Course entity = new Course();
    apply(entity, input);
    rules.validate(entity);
    return CourseDto.view(repository.saveAndFlush(entity));
  }

  public CourseDto.View update(long id, CourseDto.Input input) {
    Course entity = references.lock(Course.class, id);
    rules.beforeChange(entity);
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return CourseDto.view(entity);
  }

  public void delete(long id) {
    Course entity = references.lock(Course.class, id);
    rules.beforeDelete(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(Course entity, CourseDto.Input input) {
    entity.setTitle(input.title());
    entity.setDescription(input.description());
    entity.setCategory(references.get(Category.class, input.categoryId()));
    entity.setTeacher(references.get(User.class, input.teacherId()));
    entity.setStartDate(input.startDate());
  }
}
