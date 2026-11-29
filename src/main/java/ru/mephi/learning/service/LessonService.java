package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.CourseModule;
import ru.mephi.learning.entity.Lesson;
import ru.mephi.learning.repository.LessonRepository;
import ru.mephi.learning.web.LessonDto;

@Service
@RequiredArgsConstructor
@Transactional
public class LessonService {
  private final LessonRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<LessonDto.View> list(Pageable page) {
    return repository.findAll(page).map(LessonDto::view);
  }

  @Transactional(readOnly = true)
  public LessonDto.View get(long id) {
    return LessonDto.view(references.get(Lesson.class, id));
  }

  public LessonDto.View create(LessonDto.Input input) {
    Lesson entity = new Lesson();
    apply(entity, input);
    rules.validate(entity);
    entity.getModule().getLessons().add(entity);
    return LessonDto.view(repository.saveAndFlush(entity));
  }

  public LessonDto.View update(long id, LessonDto.Input input) {
    Lesson entity = references.lock(Lesson.class, id);
    rules.beforeChange(entity);
    if (entity.getModule().getId() != input.moduleId()) {
      throw ApiFailure.conflict("Cannot move an existing Lesson to another module");
    }
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return LessonDto.view(entity);
  }

  public void delete(long id) {
    Lesson entity = references.lock(Lesson.class, id);
    rules.beforeDelete(entity);
    entity.getModule().getLessons().remove(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(Lesson entity, LessonDto.Input input) {
    entity.setModule(references.get(CourseModule.class, input.moduleId()));
    entity.setTitle(input.title());
    entity.setContent(input.content());
    entity.setVideoUrl(input.videoUrl());
    entity.setOrderIndex(input.orderIndex());
  }
}
