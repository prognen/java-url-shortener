package ru.urlshortener.support;

import java.time.Duration;
import ru.urlshortener.application.LinkPolicy;
import ru.urlshortener.application.LinkService;
import ru.urlshortener.application.NotificationService;
import ru.urlshortener.application.UrlValidator;
import ru.urlshortener.application.UserService;
import ru.urlshortener.application.port.ShortCodeGenerator;
import ru.urlshortener.infrastructure.generator.RandomCodeGenerator;
import ru.urlshortener.infrastructure.persistence.InMemoryLinkRepository;
import ru.urlshortener.infrastructure.persistence.InMemoryNotificationRepository;
import ru.urlshortener.infrastructure.persistence.InMemoryUserRepository;

public final class TestServices {

  public static final Duration TTL = Duration.ofHours(24);
  public static final int DEFAULT_LIMIT = 10;
  public static final int MAX_LIMIT = 1000;

  public final MutableClock clock = MutableClock.startingAt("2026-11-29T10:00:00Z");
  public final InMemoryLinkRepository linkRepository = new InMemoryLinkRepository();
  public final InMemoryUserRepository userRepository = new InMemoryUserRepository();
  public final InMemoryNotificationRepository notificationRepository =
      new InMemoryNotificationRepository();
  public final NotificationService notifications;
  public final UserService users;
  public final LinkService links;

  public TestServices() {
    this(TTL, new RandomCodeGenerator(7));
  }

  public TestServices(Duration ttl) {
    this(ttl, new RandomCodeGenerator(7));
  }

  public TestServices(Duration ttl, ShortCodeGenerator generator) {
    notifications = new NotificationService(notificationRepository, clock);
    users = new UserService(userRepository, clock);
    links =
        new LinkService(
            linkRepository,
            generator,
            new UrlValidator(2048, "clck.ru"),
            notifications,
            new LinkPolicy(ttl, DEFAULT_LIMIT, MAX_LIMIT),
            clock);
  }
}
