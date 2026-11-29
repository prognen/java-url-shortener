package ru.urlshortener.domain.exception;

import java.util.Objects;
import ru.urlshortener.domain.LinkStatus;
import ru.urlshortener.domain.ShortLink;

public final class LinkUnavailableException extends ShortenerException {

  private final transient ShortLink link;
  private final LinkStatus reason;

  public LinkUnavailableException(ShortLink link, LinkStatus reason) {
    super(describe(link, reason));
    if (reason == LinkStatus.ACTIVE) {
      throw new IllegalArgumentException("active link is not unavailable");
    }
    this.link = Objects.requireNonNull(link, "link");
    this.reason = reason;
  }

  private static String describe(ShortLink link, LinkStatus reason) {
    return switch (reason) {
      case EXPIRED -> "Ссылка '" + link.code() + "' недоступна: истёк срок жизни";
      case LIMIT_REACHED -> "Ссылка '" + link.code() + "' недоступна: исчерпан лимит переходов";
      case ACTIVE -> "Ссылка '" + link.code() + "' активна";
    };
  }

  public ShortLink link() {
    return link;
  }

  public LinkStatus reason() {
    return reason;
  }
}
