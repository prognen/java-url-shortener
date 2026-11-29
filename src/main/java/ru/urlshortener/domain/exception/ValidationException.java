package ru.urlshortener.domain.exception;

public final class ValidationException extends ShortenerException {

  public ValidationException(String message) {
    super(message);
  }
}
