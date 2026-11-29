package ru.urlshortener.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Notification(
    UUID id,
    UUID userId,
    NotificationType type,
    String linkCode,
    String originalUrl,
    int clickCount,
    int maxClicks,
    Instant createdAt,
    boolean read) {

  public Notification {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(userId, "userId");
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(linkCode, "linkCode");
    Objects.requireNonNull(originalUrl, "originalUrl");
    Objects.requireNonNull(createdAt, "createdAt");
  }

  public static Notification about(UUID id, NotificationType type, ShortLink link, Instant now) {
    return new Notification(
        id,
        link.ownerId(),
        type,
        link.code(),
        link.originalUrl(),
        link.clickCount(),
        link.maxClicks(),
        now,
        false);
  }

  public Notification markRead() {
    return new Notification(
        id, userId, type, linkCode, originalUrl, clickCount, maxClicks, createdAt, true);
  }
}
