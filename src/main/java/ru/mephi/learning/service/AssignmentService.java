package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.Assignment;
import ru.mephi.learning.entity.Lesson;
import ru.mephi.learning.repository.AssignmentRepository;
import ru.mephi.learning.web.AssignmentDto;

@Service
@RequiredArgsConstructor
@Transactional
public class AssignmentService {
  private final AssignmentRepository repository;
  private final References references;
  private final ModelRules rules;
  private final ru.mephi.learning.repository.SubmissionRepository submissions;

  @Transactional(readOnly = true)
  public Page<AssignmentDto.View> list(Pageable page) {
    return repository.findAll(page).map(AssignmentDto::view);
  }

  @Transactional(readOnly = true)
  public AssignmentDto.View get(long id) {
    return AssignmentDto.view(references.get(Assignment.class, id));
  }

  public AssignmentDto.View create(AssignmentDto.Input input) {
    Assignment entity = new Assignment();
    apply(entity, input);
    rules.validate(entity);
    entity.getLesson().getAssignments().add(entity);
    return AssignmentDto.view(repository.saveAndFlush(entity));
  }

  public AssignmentDto.View update(long id, AssignmentDto.Input input) {
    Assignment entity = references.lock(Assignment.class, id);
    rules.beforeChange(entity);
    if (entity.getLesson().getId() != input.lessonId()) {
      throw ApiFailure.conflict("Cannot move an existing Assignment to another lesson");
    }
    if (submissions.existsByAssignmentId(id)
        && (!entity.getDueDate().equals(input.dueDate())
            || entity.getMaxScore() != input.maxScore()
            || !entity.getDescription().equals(input.description()))) {
      throw ApiFailure.conflict(
          "Deadline, task and grading scale are frozen after the first submission");
    }
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return AssignmentDto.view(entity);
  }

  public void delete(long id) {
    Assignment entity = references.lock(Assignment.class, id);
    rules.beforeDelete(entity);
    entity.getLesson().getAssignments().remove(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(Assignment entity, AssignmentDto.Input input) {
    entity.setLesson(references.get(Lesson.class, input.lessonId()));
    entity.setTitle(input.title());
    entity.setDescription(input.description());
    entity.setDueDate(input.dueDate());
    entity.setMaxScore(input.maxScore());
  }
}
