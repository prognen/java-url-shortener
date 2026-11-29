package ru.urlshortener.application;

import java.time.Duration;
import java.util.Objects;

public record LinkPolicy(Duration ttl, int defaultMaxClicks, int maxClicksLimit) {

  public LinkPolicy {
    Objects.requireNonNull(ttl, "ttl");
    if (ttl.isNegative() || ttl.isZero()) {
      throw new IllegalArgumentException("ttl must be positive");
    }
    if (maxClicksLimit < 1) {
      throw new IllegalArgumentException("maxClicksLimit must be positive");
    }
    if (defaultMaxClicks < 1 || defaultMaxClicks > maxClicksLimit) {
      throw new IllegalArgumentException("defaultMaxClicks must be in [1, maxClicksLimit]");
    }
  }
}
