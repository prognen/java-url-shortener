package ru.urlshortener.application.port;

import ru.urlshortener.domain.Notification;

@FunctionalInterface
public interface NotificationListener {

  void onNotification(Notification notification);
}
