package ru.urlshortener.domain.exception;

import java.util.UUID;

public final class UserNotFoundException extends ShortenerException {

  public UserNotFoundException(UUID userId) {
    super("Пользователь с UUID " + userId + " не найден");
  }
}
