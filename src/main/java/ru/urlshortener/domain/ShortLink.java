package ru.urlshortener.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ShortLink(
    String code,
    String originalUrl,
    UUID ownerId,
    Instant createdAt,
    Instant expiresAt,
    int maxClicks,
    int clickCount) {

  public ShortLink {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(originalUrl, "originalUrl");
    Objects.requireNonNull(ownerId, "ownerId");
    Objects.requireNonNull(createdAt, "createdAt");
    Objects.requireNonNull(expiresAt, "expiresAt");
    if (code.isBlank()) {
      throw new IllegalArgumentException("code must not be blank");
    }
    if (!expiresAt.isAfter(createdAt)) {
      throw new IllegalArgumentException("expiresAt must be after createdAt");
    }
    if (maxClicks < 1) {
      throw new IllegalArgumentException("maxClicks must be positive");
    }
    if (clickCount < 0) {
      throw new IllegalArgumentException("clickCount must not be negative");
    }
  }

  public boolean isExpired(Instant now) {
    return !now.isBefore(expiresAt);
  }

  public boolean isLimitReached() {
    return clickCount >= maxClicks;
  }

  public int remainingClicks() {
    return Math.max(0, maxClicks - clickCount);
  }

  public boolean isOwnedBy(UUID userId) {
    return ownerId.equals(userId);
  }

  public LinkStatus status(Instant now) {
    if (isExpired(now)) {
      return LinkStatus.EXPIRED;
    }
    if (isLimitReached()) {
      return LinkStatus.LIMIT_REACHED;
    }
    return LinkStatus.ACTIVE;
  }

  public ShortLink withClick() {
    return new ShortLink(
        code, originalUrl, ownerId, createdAt, expiresAt, maxClicks, clickCount + 1);
  }

  public ShortLink withMaxClicks(int newMaxClicks) {
    return new ShortLink(
        code, originalUrl, ownerId, createdAt, expiresAt, newMaxClicks, clickCount);
  }

  public ShortLink withOriginalUrl(String newOriginalUrl) {
    return new ShortLink(
        code, newOriginalUrl, ownerId, createdAt, expiresAt, maxClicks, clickCount);
  }
}
