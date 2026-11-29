package ru.mephi.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.learning.entity.Profile;
import ru.mephi.learning.entity.User;
import ru.mephi.learning.repository.ProfileRepository;
import ru.mephi.learning.web.ProfileDto;

@Service
@RequiredArgsConstructor
@Transactional
public class ProfileService {
  private final ProfileRepository repository;
  private final References references;
  private final ModelRules rules;

  @Transactional(readOnly = true)
  public Page<ProfileDto.View> list(Pageable page) {
    return repository.findAll(page).map(ProfileDto::view);
  }

  @Transactional(readOnly = true)
  public ProfileDto.View get(long id) {
    return ProfileDto.view(references.get(Profile.class, id));
  }

  public ProfileDto.View create(ProfileDto.Input input) {
    Profile entity = new Profile();
    apply(entity, input);
    rules.validate(entity);
    entity.getUser().setProfile(entity);
    return ProfileDto.view(repository.saveAndFlush(entity));
  }

  public ProfileDto.View update(long id, ProfileDto.Input input) {
    Profile entity = references.lock(Profile.class, id);
    rules.beforeChange(entity);
    if (entity.getUser().getId() != input.userId()) {
      throw ApiFailure.conflict("Cannot move an existing Profile to another user");
    }
    apply(entity, input);
    rules.validate(entity);
    repository.flush();
    return ProfileDto.view(entity);
  }

  public void delete(long id) {
    Profile entity = references.lock(Profile.class, id);
    rules.beforeDelete(entity);
    entity.getUser().setProfile(null);
    repository.delete(entity);
    repository.flush();
  }

  private void apply(Profile entity, ProfileDto.Input input) {
    entity.setUser(references.get(User.class, input.userId()));
    entity.setBio(input.bio());
    entity.setAvatarUrl(input.avatarUrl());
  }
}
