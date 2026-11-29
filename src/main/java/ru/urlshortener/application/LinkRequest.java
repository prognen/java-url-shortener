package ru.urlshortener.application;

import java.util.Objects;

public record LinkRequest(String url, int maxClicks) {

  public LinkRequest {
    Objects.requireNonNull(url, "url");
    if (maxClicks < 1) {
      throw new IllegalArgumentException("maxClicks must be positive");
    }
  }
}
