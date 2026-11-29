package ru.urlshortener.infrastructure.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ru.urlshortener.domain.NotificationType;
import ru.urlshortener.support.TestServices;

class ExpirationSchedulerTest {

  private final TestServices services = new TestServices(Duration.ofHours(1));
  private final UUID owner = services.users.register().id();

  @Test
  void backgroundTaskRemovesExpiredLinksWithoutUserAction() throws InterruptedException {
    services.links.create(owner, "https://example.com", null);
    services.links.create(owner, "https://example.org", null);

    try (ExpirationScheduler scheduler =
        new ExpirationScheduler(services.links, Duration.ofMillis(20))) {
      scheduler.start();
      Thread.sleep(100);
      assertThat(services.linkRepository.findAll()).hasSize(2);

      services.clock.advance(Duration.ofHours(1));
      long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
      while (!services.linkRepository.findAll().isEmpty() && System.nanoTime() < deadline) {
        Thread.sleep(10);
      }
    }

    assertThat(services.linkRepository.findAll()).isEmpty();
    assertThat(services.notifications.history(owner))
        .hasSize(2)
        .allMatch(n -> n.type() == NotificationType.EXPIRED);
  }

  @Test
  void runOnceSurvivesFailures() {
    ExpirationScheduler scheduler = new ExpirationScheduler(services.links, Duration.ofSeconds(1));
    services.notifications.addListener(n -> {
      throw new IllegalStateException("listener failure");
    });
    services.links.create(owner, "https://example.com", null);
    services.clock.advance(Duration.ofHours(2));

    scheduler.runOnce();
    scheduler.close();

    assertThat(services.linkRepository.findAll()).isEmpty();
  }

  @Test
  void rejectsNonPositiveInterval() {
    assertThatThrownBy(() -> new ExpirationScheduler(services.links, Duration.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
