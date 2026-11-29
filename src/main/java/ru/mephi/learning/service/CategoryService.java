package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.Category;
import ru.mephi.learning.repository.CategoryRepository;
import ru.mephi.learning.web.CategoryDto;

@Service
@RequiredArgsConstructor
@Transactional
public class CategoryService {
  private final CategoryRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<CategoryDto.View> list(Pageable page) {
    return repository.findAll(page).map(CategoryDto::view);
  }

  @Transactional(readOnly = true)
  public CategoryDto.View get(long id) {
    return CategoryDto.view(references.get(Category.class, id));
  }

  public CategoryDto.View create(CategoryDto.Input input) {
    Category entity = new Category();
    apply(entity, input);
    rules.validate(entity);
    return CategoryDto.view(repository.saveAndFlush(entity));
  }

  public CategoryDto.View update(long id, CategoryDto.Input input) {
    Category entity = references.lock(Category.class, id);
    rules.beforeChange(entity);
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return CategoryDto.view(entity);
  }

  public void delete(long id) {
    Category entity = references.lock(Category.class, id);
    rules.beforeDelete(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(Category entity, CategoryDto.Input input) {
    entity.setName(input.name());
  }
}
