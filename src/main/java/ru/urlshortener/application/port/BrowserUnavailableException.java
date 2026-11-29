package ru.urlshortener.application.port;

public final class BrowserUnavailableException extends Exception {

  public BrowserUnavailableException(String message) {
    super(message);
  }

  public BrowserUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
