package ru.urlshortener.cli;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import ru.urlshortener.application.LinkService;
import ru.urlshortener.application.NotificationService;
import ru.urlshortener.application.ShortUrlCodec;
import ru.urlshortener.application.UserService;
import ru.urlshortener.application.port.BrowserOpener;

public final class CliContext {

  private final LinkService links;
  private final UserService users;
  private final NotificationService notifications;
  private final ShortUrlCodec codec;
  private final BrowserOpener browser;
  private final Session session;
  private final Terminal terminal;
  private final MessageFormatter formatter;
  private final Map<String, String> settings;
  private volatile boolean exitRequested;

  public CliContext(
      LinkService links,
      UserService users,
      NotificationService notifications,
      ShortUrlCodec codec,
      BrowserOpener browser,
      Session session,
      Terminal terminal,
      MessageFormatter formatter,
      Map<String, String> settings) {
    this.links = Objects.requireNonNull(links, "links");
    this.users = Objects.requireNonNull(users, "users");
    this.notifications = Objects.requireNonNull(notifications, "notifications");
    this.codec = Objects.requireNonNull(codec, "codec");
    this.browser = Objects.requireNonNull(browser, "browser");
    this.session = Objects.requireNonNull(session, "session");
    this.terminal = Objects.requireNonNull(terminal, "terminal");
    this.formatter = Objects.requireNonNull(formatter, "formatter");
    this.settings = Collections.unmodifiableMap(new LinkedHashMap<>(settings));
  }

  public LinkService links() {
    return links;
  }

  public UserService users() {
    return users;
  }

  public NotificationService notifications() {
    return notifications;
  }

  public ShortUrlCodec codec() {
    return codec;
  }

  public BrowserOpener browser() {
    return browser;
  }

  public Session session() {
    return session;
  }

  public Terminal terminal() {
    return terminal;
  }

  public MessageFormatter formatter() {
    return formatter;
  }

  public Map<String, String> settings() {
    return settings;
  }

  public void println(String text) {
    terminal.println(text);
  }

  public UUID requireUser() {
    return session
        .currentUser()
        .orElseThrow(() ->
            new CliException(
                "Вы ещё не определены в системе. Создайте первую ссылку командой"
                    + " create <адрес> — UUID будет выдан автоматически, или войдите"
                    + " под своим UUID: login <uuid>"));
  }

  public String requireCode(String argument) {
    return codec
        .extractCode(argument)
        .orElseThrow(() ->
            new UsageException(
                "'"
                    + argument
                    + "' не похоже на короткую ссылку. Пример: "
                    + codec.toShortUrl("AbC12xY")));
  }

  public void requestExit() {
    exitRequested = true;
  }

  public boolean exitRequested() {
    return exitRequested;
  }
}
