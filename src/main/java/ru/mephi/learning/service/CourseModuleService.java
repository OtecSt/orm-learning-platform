package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.Course;
import ru.mephi.learning.entity.CourseModule;
import ru.mephi.learning.repository.CourseModuleRepository;
import ru.mephi.learning.web.CourseModuleDto;

@Service
@RequiredArgsConstructor
@Transactional
public class CourseModuleService {
  private final CourseModuleRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<CourseModuleDto.View> list(Pageable page) {
    return repository.findAll(page).map(CourseModuleDto::view);
  }

  @Transactional(readOnly = true)
  public CourseModuleDto.View get(long id) {
    return CourseModuleDto.view(references.get(CourseModule.class, id));
  }

  public CourseModuleDto.View create(CourseModuleDto.Input input) {
    CourseModule entity = new CourseModule();
    apply(entity, input);
    rules.validate(entity);
    entity.getCourse().getModules().add(entity);
    return CourseModuleDto.view(repository.saveAndFlush(entity));
  }

  public CourseModuleDto.View update(long id, CourseModuleDto.Input input) {
    CourseModule entity = references.lock(CourseModule.class, id);
    rules.beforeChange(entity);
    if (entity.getCourse().getId() != input.courseId()) {
      throw ApiFailure.conflict("Cannot move an existing CourseModule to another course");
    }
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return CourseModuleDto.view(entity);
  }

  public void delete(long id) {
    CourseModule entity = references.lock(CourseModule.class, id);
    rules.beforeDelete(entity);
    entity.getCourse().getModules().remove(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(CourseModule entity, CourseModuleDto.Input input) {
    entity.setCourse(references.get(Course.class, input.courseId()));
    entity.setTitle(input.title());
    entity.setOrderIndex(input.orderIndex());
  }
}
