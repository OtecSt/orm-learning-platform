package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.Question;
import ru.mephi.learning.entity.Quiz;
import ru.mephi.learning.repository.QuestionRepository;
import ru.mephi.learning.web.QuestionDto;

@Service
@RequiredArgsConstructor
@Transactional
public class QuestionService {
  private final QuestionRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<QuestionDto.View> list(Pageable page) {
    return repository.findAll(page).map(QuestionDto::view);
  }

  @Transactional(readOnly = true)
  public QuestionDto.View get(long id) {
    return QuestionDto.view(references.get(Question.class, id));
  }

  public QuestionDto.View create(QuestionDto.Input input) {
    Question entity = new Question();
    apply(entity, input);
    rules.validate(entity);
    entity.getQuiz().getQuestions().add(entity);
    return QuestionDto.view(repository.saveAndFlush(entity));
  }

  public QuestionDto.View update(long id, QuestionDto.Input input) {
    Question entity = references.lock(Question.class, id);
    rules.beforeChange(entity);
    if (entity.getQuiz().getId() != input.quizId()) {
      throw ApiFailure.conflict("Cannot move an existing Question to another quiz");
    }
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return QuestionDto.view(entity);
  }

  public void delete(long id) {
    Question entity = references.lock(Question.class, id);
    rules.beforeDelete(entity);
    entity.getQuiz().getQuestions().remove(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(Question entity, QuestionDto.Input input) {
    entity.setQuiz(references.get(Quiz.class, input.quizId()));
    entity.setText(input.text());
    entity.setType(input.type());
  }
}
