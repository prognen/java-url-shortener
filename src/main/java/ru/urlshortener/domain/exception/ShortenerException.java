package ru.urlshortener.domain.exception;

public abstract class ShortenerException extends RuntimeException {

  protected ShortenerException(String message) {
    super(message);
  }

  protected ShortenerException(String message, Throwable cause) {
    super(message, cause);
  }
}
