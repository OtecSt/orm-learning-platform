package ru.mephi.learning.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class References {
  private final EntityManager entityManager;

  public <T> T get(Class<T> type, long id) {
    T entity = entityManager.find(type, id);
    if (entity == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, type.getSimpleName() + " not found");
    }
    return entity;
  }

  public <T> T lock(Class<T> type, long id) {
    T entity = entityManager.find(type, id, LockModeType.PESSIMISTIC_WRITE);
    if (entity == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, type.getSimpleName() + " not found");
    }
    return entity;
  }
}
