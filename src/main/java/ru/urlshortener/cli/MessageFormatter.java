package ru.urlshortener.cli;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import ru.urlshortener.application.ShortUrlCodec;
import ru.urlshortener.domain.LinkStatus;
import ru.urlshortener.domain.Notification;
import ru.urlshortener.domain.ShortLink;
import ru.urlshortener.domain.exception.AccessDeniedException;
import ru.urlshortener.domain.exception.LinkNotFoundException;
import ru.urlshortener.domain.exception.LinkUnavailableException;
import ru.urlshortener.domain.exception.ShortenerException;

public final class MessageFormatter {

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
  private static final int URL_PREVIEW_LENGTH = 60;

  private final ShortUrlCodec codec;
  private final Clock clock;

  public MessageFormatter(ShortUrlCodec codec, Clock clock) {
    this.codec = Objects.requireNonNull(codec, "codec");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  public String shortUrl(String code) {
    return codec.toShortUrl(code);
  }

  public String instant(Instant instant) {
    return DATE_TIME.format(instant.atZone(clock.getZone()));
  }

  public static String duration(Duration duration) {
    if (duration.isNegative() || duration.isZero()) {
      return "0 с";
    }
    long days = duration.toDays();
    long hours = duration.toHoursPart();
    long minutes = duration.toMinutesPart();
    long seconds = duration.toSecondsPart();
    List<String> parts = new ArrayList<>();
    if (days > 0) {
      parts.add(days + " д");
    }
    if (hours > 0) {
      parts.add(hours + " ч");
    }
    if (minutes > 0 && days == 0) {
      parts.add(minutes + " мин");
    }
    if (seconds > 0 && days == 0 && hours == 0) {
      parts.add(seconds + " с");
    }
    if (parts.isEmpty()) {
      return "менее 1 с";
    }
    return String.join(" ", parts);
  }

  public String status(ShortLink link) {
    return switch (link.status(clock.instant())) {
      case ACTIVE -> "активна";
      case LIMIT_REACHED -> "заблокирована: лимит исчерпан";
      case EXPIRED -> "истёк срок жизни";
    };
  }

  public String clicks(ShortLink link) {
    return link.clickCount() + " из " + link.maxClicks();
  }

  public String timeLeft(ShortLink link) {
    Duration left = Duration.between(clock.instant(), link.expiresAt());
    if (left.getNano() > 0) {
      left = left.withNanos(0).plusSeconds(1);
    }
    return duration(left);
  }

  public List<String> details(ShortLink link) {
    return List.of(
        "  Короткая ссылка: " + shortUrl(link.code()),
        "  Исходный адрес:  " + link.originalUrl(),
        "  Переходы:        " + clicks(link) + " (осталось " + link.remainingClicks() + ")",
        "  Создана:         " + instant(link.createdAt()),
        "  Истекает:        " + instant(link.expiresAt()) + " (через " + timeLeft(link) + ")",
        "  Статус:          " + status(link));
  }

  public List<String> table(List<ShortLink> links) {
    List<String> rows = new ArrayList<>();
    String format = "  %-3s %-" + (codec.domain().length() + 12) + "s %-11s %-15s %-30s %s";
    rows.add(
        String.format(
            format,
            "№",
            "Короткая ссылка",
            "Переходы",
            "Истекает через",
            "Статус",
            "Исходный адрес"));
    int index = 1;
    for (ShortLink link : links) {
      rows.add(
          String.format(
              format,
              index++,
              shortUrl(link.code()),
              link.clickCount() + "/" + link.maxClicks(),
              timeLeft(link),
              status(link),
              preview(link.originalUrl())));
    }
    return rows;
  }

  public String notification(Notification notification) {
    String shortUrl = shortUrl(notification.linkCode());
    return switch (notification.type()) {
      case LIMIT_REACHED ->
          "[Уведомление] Лимит переходов по ссылке "
              + shortUrl
              + " исчерпан ("
              + notification.clickCount()
              + " из "
              + notification.maxClicks()
              + "), ссылка заблокирована.\n"
              + "  Исходный адрес: "
              + notification.originalUrl()
              + "\n  Увеличьте лимит: edit "
              + shortUrl
              + " limit <число> или создайте новую ссылку: create "
              + notification.originalUrl();
      case EXPIRED ->
          "[Уведомление] Срок жизни ссылки "
              + shortUrl
              + " истёк, ссылка удалена (переходов: "
              + notification.clickCount()
              + " из "
              + notification.maxClicks()
              + ").\n"
              + "  Исходный адрес: "
              + notification.originalUrl()
              + "\n  Создайте новую ссылку: create "
              + notification.originalUrl();
    };
  }

  public String historyLine(Notification notification) {
    String reason =
        switch (notification.type()) {
          case LIMIT_REACHED -> "лимит переходов исчерпан";
          case EXPIRED -> "истёк срок жизни";
        };
    return "  "
        + instant(notification.createdAt())
        + "  "
        + shortUrl(notification.linkCode())
        + "  "
        + reason
        + "  ("
        + preview(notification.originalUrl())
        + ")";
  }

  public String error(ShortenerException exception, UUID currentUser) {
    return switch (exception) {
      case LinkNotFoundException e ->
          "Ссылка "
              + shortUrl(e.code())
              + " не найдена: возможно, её удалил владелец или истёк срок её жизни";
      case AccessDeniedException e ->
          "Доступ запрещён: ссылка "
              + shortUrl(e.code())
              + " принадлежит другому пользователю. Изменять и удалять ссылку может только её автор";
      case LinkUnavailableException e -> unavailable(e, currentUser);
      default -> exception.getMessage();
    };
  }

  private String unavailable(LinkUnavailableException exception, UUID currentUser) {
    ShortLink link = exception.link();
    String shortUrl = shortUrl(link.code());
    boolean owner = link.isOwnedBy(currentUser);
    if (exception.reason() == LinkStatus.EXPIRED) {
      return "Ссылка "
          + shortUrl
          + " недоступна: истёк срок её жизни ("
          + instant(link.expiresAt())
          + "), ссылка удалена.\n"
          + "  Создайте новую ссылку: create "
          + link.originalUrl();
    }
    String message =
        "Ссылка " + shortUrl + " недоступна: исчерпан лимит переходов (" + clicks(link) + ").";
    if (owner) {
      return message
          + "\n  Увеличьте лимит: edit "
          + shortUrl
          + " limit <число> или создайте новую ссылку: create "
          + link.originalUrl();
    }
    return message + "\n  Попросите автора ссылки создать новую.";
  }

  private static String preview(String url) {
    if (url.length() <= URL_PREVIEW_LENGTH) {
      return url;
    }
    return url.substring(0, URL_PREVIEW_LENGTH - 3) + "...";
  }
}
