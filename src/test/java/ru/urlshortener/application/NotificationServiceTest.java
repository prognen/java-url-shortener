package ru.urlshortener.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ru.urlshortener.application.port.NotificationListener;
import ru.urlshortener.domain.Notification;
import ru.urlshortener.domain.NotificationType;
import ru.urlshortener.domain.ShortLink;
import ru.urlshortener.support.TestServices;

class NotificationServiceTest {

  private final TestServices services = new TestServices();
  private final NotificationService notifications = services.notifications;
  private final UUID owner = services.users.register().id();

  private ShortLink link() {
    return services.links.create(owner, "https://example.com", 3);
  }

  @Test
  void publishStoresNotificationAndInformsListeners() {
    List<Notification> received = new ArrayList<>();
    notifications.addListener(received::add);

    Notification published = notifications.publish(NotificationType.EXPIRED, link());

    assertThat(received).containsExactly(published);
    assertThat(published.userId()).isEqualTo(owner);
    assertThat(published.read()).isFalse();
    assertThat(notifications.history(owner)).containsExactly(published);
  }

  @Test
  void takeUnreadReturnsEachNotificationOnceInChronologicalOrder() {
    ShortLink link = link();
    Notification first = notifications.publish(NotificationType.LIMIT_REACHED, link);
    services.clock.advance(Duration.ofMinutes(1));
    Notification second = notifications.publish(NotificationType.EXPIRED, link);

    assertThat(notifications.takeUnread(owner))
        .extracting(Notification::id)
        .containsExactly(first.id(), second.id());
    assertThat(notifications.takeUnread(owner)).isEmpty();
    assertThat(notifications.history(owner)).hasSize(2).allMatch(Notification::read);
  }

  @Test
  void markReadIfUnreadWorksOnlyOnce() {
    Notification notification = notifications.publish(NotificationType.EXPIRED, link());

    assertThat(notifications.markReadIfUnread(notification.id())).isTrue();
    assertThat(notifications.markReadIfUnread(notification.id())).isFalse();
    assertThat(notifications.markReadIfUnread(UUID.randomUUID())).isFalse();
    assertThat(notifications.takeUnread(owner)).isEmpty();
  }

  @Test
  void failingListenerDoesNotBreakPublishing() {
    List<Notification> received = new ArrayList<>();
    notifications.addListener(n -> {
      throw new IllegalStateException("boom");
    });
    notifications.addListener(received::add);

    notifications.publish(NotificationType.EXPIRED, link());

    assertThat(received).hasSize(1);
  }

  @Test
  void removedListenerIsNotCalled() {
    List<Notification> received = new ArrayList<>();
    NotificationListener listener = received::add;
    notifications.addListener(listener);
    notifications.removeListener(listener);

    notifications.publish(NotificationType.EXPIRED, link());

    assertThat(received).isEmpty();
  }
}
