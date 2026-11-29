package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.CourseModule;
import ru.mephi.learning.entity.Quiz;
import ru.mephi.learning.repository.QuizRepository;
import ru.mephi.learning.web.QuizDto;

@Service
@RequiredArgsConstructor
@Transactional
public class QuizService {
  private final QuizRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<QuizDto.View> list(Pageable page) {
    return repository.findAll(page).map(QuizDto::view);
  }

  @Transactional(readOnly = true)
  public QuizDto.View get(long id) {
    return QuizDto.view(references.get(Quiz.class, id));
  }

  public QuizDto.View create(QuizDto.Input input) {
    Quiz entity = new Quiz();
    apply(entity, input);
    rules.validate(entity);
    entity.getModule().setQuiz(entity);
    return QuizDto.view(repository.saveAndFlush(entity));
  }

  public QuizDto.View update(long id, QuizDto.Input input) {
    Quiz entity = references.lock(Quiz.class, id);
    rules.beforeChange(entity);
    if (entity.getModule().getId() != input.moduleId()) {
      throw ApiFailure.conflict("Cannot move an existing Quiz to another module");
    }
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return QuizDto.view(entity);
  }

  public void delete(long id) {
    Quiz entity = references.lock(Quiz.class, id);
    rules.beforeDelete(entity);
    entity.getModule().setQuiz(null);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(Quiz entity, QuizDto.Input input) {
    entity.setModule(references.get(CourseModule.class, input.moduleId()));
    entity.setTitle(input.title());
  }
}
