package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.Tag;
import ru.mephi.learning.repository.TagRepository;
import ru.mephi.learning.web.TagDto;

@Service
@RequiredArgsConstructor
@Transactional
public class TagService {
  private final TagRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<TagDto.View> list(Pageable page) {
    return repository.findAll(page).map(TagDto::view);
  }

  @Transactional(readOnly = true)
  public TagDto.View get(long id) {
    return TagDto.view(references.get(Tag.class, id));
  }

  public TagDto.View create(TagDto.Input input) {
    Tag entity = new Tag();
    apply(entity, input);
    rules.validate(entity);
    return TagDto.view(repository.saveAndFlush(entity));
  }

  public TagDto.View update(long id, TagDto.Input input) {
    Tag entity = references.lock(Tag.class, id);
    rules.beforeChange(entity);
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return TagDto.view(entity);
  }

  public void delete(long id) {
    Tag entity = references.lock(Tag.class, id);
    rules.beforeDelete(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(Tag entity, TagDto.Input input) {
    entity.setName(input.name());
  }
}
