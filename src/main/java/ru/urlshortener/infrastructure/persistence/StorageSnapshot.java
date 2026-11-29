package ru.urlshortener.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import ru.urlshortener.domain.Notification;
import ru.urlshortener.domain.NotificationType;
import ru.urlshortener.domain.ShortLink;
import ru.urlshortener.domain.User;

public record StorageSnapshot(
    int version,
    List<StoredUser> users,
    List<StoredLink> links,
    List<StoredNotification> notifications) {

  public static final int CURRENT_VERSION = 1;

  public StorageSnapshot {
    users = users == null ? List.of() : List.copyOf(users);
    links = links == null ? List.of() : List.copyOf(links);
    notifications = notifications == null ? List.of() : List.copyOf(notifications);
  }

  public static StorageSnapshot empty() {
    return new StorageSnapshot(CURRENT_VERSION, List.of(), List.of(), List.of());
  }

  public static StorageSnapshot of(
      List<User> users, List<ShortLink> links, List<Notification> notifications) {
    return new StorageSnapshot(
        CURRENT_VERSION,
        users.stream().map(StoredUser::from).toList(),
        links.stream().map(StoredLink::from).toList(),
        notifications.stream().map(StoredNotification::from).toList());
  }

  public List<User> toUsers() {
    return users.stream().map(StoredUser::toDomain).toList();
  }

  public List<ShortLink> toLinks() {
    return links.stream().map(StoredLink::toDomain).toList();
  }

  public List<Notification> toNotifications() {
    return notifications.stream().map(StoredNotification::toDomain).toList();
  }

  public record StoredUser(UUID id, Instant createdAt) {

    static StoredUser from(User user) {
      return new StoredUser(user.id(), user.createdAt());
    }

    User toDomain() {
      return new User(id, createdAt);
    }
  }

  public record StoredLink(
      String code,
      String originalUrl,
      UUID ownerId,
      Instant createdAt,
      Instant expiresAt,
      int maxClicks,
      int clickCount) {

    static StoredLink from(ShortLink link) {
      return new StoredLink(
          link.code(),
          link.originalUrl(),
          link.ownerId(),
          link.createdAt(),
          link.expiresAt(),
          link.maxClicks(),
          link.clickCount());
    }

    ShortLink toDomain() {
      return new ShortLink(code, originalUrl, ownerId, createdAt, expiresAt, maxClicks, clickCount);
    }
  }

  public record StoredNotification(
      UUID id,
      UUID userId,
      NotificationType type,
      String linkCode,
      String originalUrl,
      int clickCount,
      int maxClicks,
      Instant createdAt,
      boolean read) {

    static StoredNotification from(Notification notification) {
      return new StoredNotification(
          notification.id(),
          notification.userId(),
          notification.type(),
          notification.linkCode(),
          notification.originalUrl(),
          notification.clickCount(),
          notification.maxClicks(),
          notification.createdAt(),
          notification.read());
    }

    Notification toDomain() {
      return new Notification(
          id, userId, type, linkCode, originalUrl, clickCount, maxClicks, createdAt, read);
    }
  }
}
