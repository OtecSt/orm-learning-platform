package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.Course;
import ru.mephi.learning.entity.CourseReview;
import ru.mephi.learning.entity.User;
import ru.mephi.learning.repository.CourseReviewRepository;
import ru.mephi.learning.web.CourseReviewDto;

@Service
@RequiredArgsConstructor
@Transactional
public class CourseReviewService {
  private final CourseReviewRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<CourseReviewDto.View> list(Pageable page) {
    return repository.findAll(page).map(CourseReviewDto::view);
  }

  @Transactional(readOnly = true)
  public CourseReviewDto.View get(long id) {
    return CourseReviewDto.view(references.get(CourseReview.class, id));
  }

  public CourseReviewDto.View create(CourseReviewDto.Input input) {
    CourseReview entity = new CourseReview();
    apply(entity, input);
    rules.validate(entity);
    return CourseReviewDto.view(repository.saveAndFlush(entity));
  }

  public CourseReviewDto.View update(long id, CourseReviewDto.Input input) {
    CourseReview entity = references.lock(CourseReview.class, id);
    rules.beforeChange(entity);
    if (entity.getStudent().getId() != input.studentId()) {
      throw ApiFailure.conflict("Cannot move an existing CourseReview to another student");
    }
    if (entity.getCourse().getId() != input.courseId()) {
      throw ApiFailure.conflict("Cannot move an existing CourseReview to another course");
    }
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return CourseReviewDto.view(entity);
  }

  public void delete(long id) {
    CourseReview entity = references.lock(CourseReview.class, id);
    rules.beforeDelete(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(CourseReview entity, CourseReviewDto.Input input) {
    entity.setStudent(references.get(User.class, input.studentId()));
    entity.setCourse(references.get(Course.class, input.courseId()));
    entity.setRating(input.rating());
    entity.setComment(input.comment());
    if (entity.getCreatedAt() == null) {
      entity.setCreatedAt(java.time.Instant.now());
    }
  }
}
