package ru.urlshortener.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import ru.urlshortener.application.port.NotificationRepository;
import ru.urlshortener.domain.Notification;

public final class InMemoryNotificationRepository implements NotificationRepository {

  private final Map<UUID, Notification> notifications = new ConcurrentHashMap<>();
  private final Runnable onChange;

  public InMemoryNotificationRepository() {
    this(List.of(), () -> {});
  }

  public InMemoryNotificationRepository(Collection<Notification> initial, Runnable onChange) {
    this.onChange = Objects.requireNonNull(onChange, "onChange");
    initial.forEach(notification -> notifications.put(notification.id(), notification));
  }

  @Override
  public void save(Notification notification) {
    notifications.put(notification.id(), notification);
    onChange.run();
  }

  @Override
  public Optional<Notification> findById(UUID id) {
    return Optional.ofNullable(notifications.get(id));
  }

  @Override
  public List<Notification> findByUser(UUID userId) {
    return notifications.values().stream()
        .filter(notification -> notification.userId().equals(userId))
        .toList();
  }

  @Override
  public List<Notification> findAll() {
    return List.copyOf(notifications.values());
  }
}
