package ru.urlshortener.application;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import ru.urlshortener.application.port.NotificationListener;
import ru.urlshortener.application.port.NotificationRepository;
import ru.urlshortener.domain.Notification;
import ru.urlshortener.domain.NotificationType;
import ru.urlshortener.domain.ShortLink;

public final class NotificationService {

  private static final Logger LOG = System.getLogger(NotificationService.class.getName());
  private static final Comparator<Notification> CHRONOLOGICAL =
      Comparator.comparing(Notification::createdAt);

  private final NotificationRepository repository;
  private final Clock clock;
  private final List<NotificationListener> listeners = new CopyOnWriteArrayList<>();

  public NotificationService(NotificationRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  public void addListener(NotificationListener listener) {
    listeners.add(Objects.requireNonNull(listener, "listener"));
  }

  public void removeListener(NotificationListener listener) {
    listeners.remove(listener);
  }

  public Notification publish(NotificationType type, ShortLink link) {
    Notification notification;
    synchronized (this) {
      notification = Notification.about(UUID.randomUUID(), type, link, clock.instant());
      repository.save(notification);
    }
    LOG.log(
        Level.INFO,
        "Уведомление {0} для пользователя {1}: ссылка {2} -> {3} (переходы {4}/{5})",
        type,
        notification.userId(),
        notification.linkCode(),
        notification.originalUrl(),
        notification.clickCount(),
        notification.maxClicks());
    for (NotificationListener listener : listeners) {
      try {
        listener.onNotification(notification);
      } catch (RuntimeException e) {
        LOG.log(Level.WARNING, "Обработчик уведомлений завершился с ошибкой", e);
      }
    }
    return notification;
  }

  public synchronized boolean markReadIfUnread(UUID notificationId) {
    return repository
        .findById(notificationId)
        .filter(notification -> !notification.read())
        .map(notification -> {
          repository.save(notification.markRead());
          return true;
        })
        .orElse(false);
  }

  public synchronized List<Notification> takeUnread(UUID userId) {
    List<Notification> unread =
        repository.findByUser(userId).stream()
            .filter(notification -> !notification.read())
            .sorted(CHRONOLOGICAL)
            .toList();
    unread.forEach(notification -> repository.save(notification.markRead()));
    return unread;
  }

  public synchronized List<Notification> history(UUID userId) {
    return repository.findByUser(userId).stream().sorted(CHRONOLOGICAL).toList();
  }
}
