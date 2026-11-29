package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.AnswerOption;
import ru.mephi.learning.entity.Question;
import ru.mephi.learning.repository.AnswerOptionRepository;
import ru.mephi.learning.web.AnswerOptionDto;

@Service
@RequiredArgsConstructor
@Transactional
public class AnswerOptionService {
  private final AnswerOptionRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<AnswerOptionDto.View> list(Pageable page) {
    return repository.findAll(page).map(AnswerOptionDto::view);
  }

  @Transactional(readOnly = true)
  public AnswerOptionDto.View get(long id) {
    return AnswerOptionDto.view(references.get(AnswerOption.class, id));
  }

  public AnswerOptionDto.View create(AnswerOptionDto.Input input) {
    AnswerOption entity = new AnswerOption();
    apply(entity, input);
    rules.validate(entity);
    entity.getQuestion().getOptions().add(entity);
    return AnswerOptionDto.view(repository.saveAndFlush(entity));
  }

  public AnswerOptionDto.View update(long id, AnswerOptionDto.Input input) {
    AnswerOption entity = references.lock(AnswerOption.class, id);
    rules.beforeChange(entity);
    if (entity.getQuestion().getId() != input.questionId()) {
      throw ApiFailure.conflict("Cannot move an existing AnswerOption to another question");
    }
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return AnswerOptionDto.view(entity);
  }

  public void delete(long id) {
    AnswerOption entity = references.lock(AnswerOption.class, id);
    rules.beforeDelete(entity);
    entity.getQuestion().getOptions().remove(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(AnswerOption entity, AnswerOptionDto.Input input) {
    entity.setQuestion(references.get(Question.class, input.questionId()));
    entity.setText(input.text());
    entity.setCorrect(input.correct());
  }
}
