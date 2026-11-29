package ru.urlshortener.cli;

import java.util.Objects;
import ru.urlshortener.application.NotificationService;
import ru.urlshortener.application.port.NotificationListener;
import ru.urlshortener.domain.Notification;

public final class ConsoleNotifier implements NotificationListener {

  private final Session session;
  private final Terminal terminal;
  private final MessageFormatter formatter;
  private final NotificationService notifications;

  public ConsoleNotifier(
      Session session,
      Terminal terminal,
      MessageFormatter formatter,
      NotificationService notifications) {
    this.session = Objects.requireNonNull(session, "session");
    this.terminal = Objects.requireNonNull(terminal, "terminal");
    this.formatter = Objects.requireNonNull(formatter, "formatter");
    this.notifications = Objects.requireNonNull(notifications, "notifications");
  }

  @Override
  public void onNotification(Notification notification) {
    if (!session.isCurrent(notification.userId()) || !terminal.isAwaitingInput()) {
      return;
    }
    if (notifications.markReadIfUnread(notification.id())) {
      terminal.printAsync(formatter.notification(notification));
    }
  }
}
