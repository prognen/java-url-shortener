package ru.urlshortener.application;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import ru.urlshortener.application.port.LinkRepository;
import ru.urlshortener.application.port.ShortCodeGenerator;
import ru.urlshortener.domain.LinkStatus;
import ru.urlshortener.domain.NotificationType;
import ru.urlshortener.domain.ShortLink;
import ru.urlshortener.domain.exception.AccessDeniedException;
import ru.urlshortener.domain.exception.CodeGenerationException;
import ru.urlshortener.domain.exception.LinkNotFoundException;
import ru.urlshortener.domain.exception.LinkUnavailableException;
import ru.urlshortener.domain.exception.ValidationException;

public final class LinkService {

  static final int MAX_GENERATION_ATTEMPTS = 50;

  private final LinkRepository links;
  private final ShortCodeGenerator codeGenerator;
  private final UrlValidator urlValidator;
  private final NotificationService notifications;
  private final LinkPolicy policy;
  private final Clock clock;
  private final Object lock = new Object();

  public LinkService(
      LinkRepository links,
      ShortCodeGenerator codeGenerator,
      UrlValidator urlValidator,
      NotificationService notifications,
      LinkPolicy policy,
      Clock clock) {
    this.links = Objects.requireNonNull(links, "links");
    this.codeGenerator = Objects.requireNonNull(codeGenerator, "codeGenerator");
    this.urlValidator = Objects.requireNonNull(urlValidator, "urlValidator");
    this.notifications = Objects.requireNonNull(notifications, "notifications");
    this.policy = Objects.requireNonNull(policy, "policy");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  public LinkPolicy policy() {
    return policy;
  }

  public LinkRequest prepare(String rawUrl, Integer requestedMaxClicks) {
    String url = urlValidator.normalize(rawUrl);
    int maxClicks =
        requestedMaxClicks == null ? policy.defaultMaxClicks() : checkLimit(requestedMaxClicks);
    return new LinkRequest(url, maxClicks);
  }

  public ShortLink create(UUID ownerId, String rawUrl, Integer requestedMaxClicks) {
    return create(ownerId, prepare(rawUrl, requestedMaxClicks));
  }

  public ShortLink create(UUID ownerId, LinkRequest request) {
    Objects.requireNonNull(ownerId, "ownerId");
    Objects.requireNonNull(request, "request");
    synchronized (lock) {
      Instant now = clock.instant();
      ShortLink link =
          new ShortLink(
              nextUniqueCode(),
              request.url(),
              ownerId,
              now,
              now.plus(policy.ttl()),
              request.maxClicks(),
              0);
      links.save(link);
      return link;
    }
  }

  public ShortLink follow(String code) {
    synchronized (lock) {
      ShortLink link = findExisting(code);
      if (link.isLimitReached()) {
        throw new LinkUnavailableException(link, LinkStatus.LIMIT_REACHED);
      }
      ShortLink clicked = link.withClick();
      links.save(clicked);
      if (clicked.isLimitReached()) {
        notifications.publish(NotificationType.LIMIT_REACHED, clicked);
      }
      return clicked;
    }
  }

  public List<ShortLink> listOwned(UUID ownerId) {
    Objects.requireNonNull(ownerId, "ownerId");
    synchronized (lock) {
      removeExpired();
      return links.findByOwner(ownerId).stream()
          .sorted(Comparator.comparing(ShortLink::createdAt).thenComparing(ShortLink::code))
          .toList();
    }
  }

  public ShortLink getOwned(UUID requesterId, String code) {
    synchronized (lock) {
      return findOwned(requesterId, code);
    }
  }

  public ShortLink updateMaxClicks(UUID requesterId, String code, int newMaxClicks) {
    checkLimit(newMaxClicks);
    synchronized (lock) {
      ShortLink link = findOwned(requesterId, code);
      if (newMaxClicks <= link.clickCount()) {
        throw new ValidationException(
            "Новый лимит должен быть больше уже совершённых переходов ("
                + link.clickCount()
                + "). Чтобы отключить ссылку, удалите её командой delete");
      }
      ShortLink updated = link.withMaxClicks(newMaxClicks);
      links.save(updated);
      return updated;
    }
  }

  public ShortLink updateOriginalUrl(UUID requesterId, String code, String rawUrl) {
    String url = urlValidator.normalize(rawUrl);
    synchronized (lock) {
      ShortLink updated = findOwned(requesterId, code).withOriginalUrl(url);
      links.save(updated);
      return updated;
    }
  }

  public ShortLink delete(UUID requesterId, String code) {
    synchronized (lock) {
      ShortLink link = findOwned(requesterId, code);
      links.deleteByCode(link.code());
      return link;
    }
  }

  public List<ShortLink> removeExpired() {
    synchronized (lock) {
      Instant now = clock.instant();
      List<ShortLink> removed = new ArrayList<>();
      for (ShortLink link : links.findAll()) {
        if (link.isExpired(now) && expire(link)) {
          removed.add(link);
        }
      }
      return removed;
    }
  }

  private ShortLink findOwned(UUID requesterId, String code) {
    Objects.requireNonNull(requesterId, "requesterId");
    ShortLink link = findExisting(code);
    if (!link.isOwnedBy(requesterId)) {
      throw new AccessDeniedException(code);
    }
    return link;
  }

  private ShortLink findExisting(String code) {
    Objects.requireNonNull(code, "code");
    ShortLink link = links.findByCode(code).orElseThrow(() -> new LinkNotFoundException(code));
    if (link.isExpired(clock.instant())) {
      expire(link);
      throw new LinkUnavailableException(link, LinkStatus.EXPIRED);
    }
    return link;
  }

  private boolean expire(ShortLink link) {
    boolean deleted = links.deleteByCode(link.code());
    if (deleted) {
      notifications.publish(NotificationType.EXPIRED, link);
    }
    return deleted;
  }

  private int checkLimit(int maxClicks) {
    if (maxClicks < 1 || maxClicks > policy.maxClicksLimit()) {
      throw new ValidationException(
          "Лимит переходов должен быть целым числом от 1 до " + policy.maxClicksLimit());
    }
    return maxClicks;
  }

  private String nextUniqueCode() {
    for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
      String code = codeGenerator.generate();
      if (!links.existsByCode(code)) {
        return code;
      }
    }
    throw new CodeGenerationException(MAX_GENERATION_ATTEMPTS);
  }
}
