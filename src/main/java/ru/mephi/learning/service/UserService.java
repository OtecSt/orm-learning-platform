package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.User;
import ru.mephi.learning.repository.UserRepository;
import ru.mephi.learning.web.UserDto;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
  private final UserRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<UserDto.View> list(Pageable page) {
    return repository.findAll(page).map(UserDto::view);
  }

  @Transactional(readOnly = true)
  public UserDto.View get(long id) {
    return UserDto.view(references.get(User.class, id));
  }

  public UserDto.View create(UserDto.Input input) {
    User entity = new User();
    apply(entity, input);
    rules.validate(entity);
    return UserDto.view(repository.saveAndFlush(entity));
  }

  public UserDto.View update(long id, UserDto.Input input) {
    User entity = references.lock(User.class, id);
    rules.beforeChange(entity);
    if (entity.getRole() != input.role()) {
      throw ApiFailure.conflict("A user's role cannot be changed");
    }
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return UserDto.view(entity);
  }

  public void delete(long id) {
    User entity = references.lock(User.class, id);
    rules.beforeDelete(entity);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(User entity, UserDto.Input input) {
    entity.setName(input.name());
    entity.setEmail(input.email().trim().toLowerCase(java.util.Locale.ROOT));
    entity.setRole(input.role());
  }
}
