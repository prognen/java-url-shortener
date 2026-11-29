package ru.urlshortener.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ru.urlshortener.domain.Notification;

public interface NotificationRepository {

  void save(Notification notification);

  Optional<Notification> findById(UUID id);

  List<Notification> findByUser(UUID userId);

  List<Notification> findAll();
}
