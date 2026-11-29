package ru.urlshortener.domain.exception;

public final class CodeGenerationException extends ShortenerException {

  public CodeGenerationException(int attempts) {
    super(
        "Не удалось сгенерировать уникальный код за "
            + attempts
            + " попыток. Увеличьте shortener.code.length в конфигурации");
  }
}
