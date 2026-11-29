package ru.urlshortener.domain.exception;

public final class LinkNotFoundException extends ShortenerException {

  private final String code;

  public LinkNotFoundException(String code) {
    super("Короткая ссылка с кодом '" + code + "' не найдена или уже удалена");
    this.code = code;
  }

  public String code() {
    return code;
  }
}
