package ru.urlshortener.domain.exception;

public final class AccessDeniedException extends ShortenerException {

  private final String code;

  public AccessDeniedException(String code) {
    super("Доступ запрещён: ссылка '" + code + "' принадлежит другому пользователю");
    this.code = code;
  }

  public String code() {
    return code;
  }
}
