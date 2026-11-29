package ru.urlshortener;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import ru.urlshortener.application.LinkService;
import ru.urlshortener.application.NotificationService;
import ru.urlshortener.application.ShortUrlCodec;
import ru.urlshortener.application.UrlValidator;
import ru.urlshortener.application.UserService;
import ru.urlshortener.application.port.BrowserOpener;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.ConsoleApp;
import ru.urlshortener.cli.ConsoleNotifier;
import ru.urlshortener.cli.MessageFormatter;
import ru.urlshortener.cli.Session;
import ru.urlshortener.cli.Terminal;
import ru.urlshortener.infrastructure.config.AppConfig;
import ru.urlshortener.infrastructure.config.ConfigLoader;
import ru.urlshortener.infrastructure.generator.RandomCodeGenerator;
import ru.urlshortener.infrastructure.persistence.DataStore;
import ru.urlshortener.infrastructure.persistence.JsonFileStorage;
import ru.urlshortener.infrastructure.scheduling.ExpirationScheduler;

public final class Application implements AutoCloseable {

  private final AppConfig config;
  private final DataStore dataStore;
  private final LinkService linkService;
  private final UserService userService;
  private final NotificationService notificationService;
  private final Session session;
  private final ConsoleApp console;
  private ExpirationScheduler scheduler;

  private Application(AppConfig config, Clock clock, BrowserOpener browser, Terminal terminal) {
    this.config = config;
    this.dataStore =
        config
            .storage()
            .map(path -> DataStore.fileBacked(new JsonFileStorage(path)))
            .orElseGet(DataStore::inMemory);
    ShortUrlCodec codec = new ShortUrlCodec(config.shortDomain());
    this.notificationService = new NotificationService(dataStore.notifications(), clock);
    this.userService = new UserService(dataStore.users(), clock);
    this.linkService =
        new LinkService(
            dataStore.links(),
            new RandomCodeGenerator(config.codeLength()),
            new UrlValidator(config.maxUrlLength(), codec.domain()),
            notificationService,
            config.linkPolicy(),
            clock);
    this.session = new Session();
    MessageFormatter formatter = new MessageFormatter(codec, clock);
    notificationService.addListener(
        new ConsoleNotifier(session, terminal, formatter, notificationService));
    CliContext context =
        new CliContext(
            linkService,
            userService,
            notificationService,
            codec,
            browser,
            session,
            terminal,
            formatter,
            describe(config));
    this.console = new ConsoleApp(context);
  }

  public static Application create(
      AppConfig config, Clock clock, BrowserOpener browser, Terminal terminal) {
    Objects.requireNonNull(config, "config");
    Objects.requireNonNull(clock, "clock");
    Objects.requireNonNull(browser, "browser");
    Objects.requireNonNull(terminal, "terminal");
    return new Application(config, clock, browser, terminal);
  }

  public synchronized void startBackgroundCleanup() {
    if (scheduler == null) {
      linkService.removeExpired();
      scheduler = new ExpirationScheduler(linkService, config.cleanupInterval());
      scheduler.start();
    }
  }

  public void run() {
    console.run();
  }

  public ConsoleApp console() {
    return console;
  }

  public LinkService links() {
    return linkService;
  }

  public UserService users() {
    return userService;
  }

  public NotificationService notifications() {
    return notificationService;
  }

  public Session session() {
    return session;
  }

  public DataStore dataStore() {
    return dataStore;
  }

  @Override
  public synchronized void close() {
    if (scheduler != null) {
      scheduler.close();
      scheduler = null;
    }
    dataStore.persist();
  }

  static Map<String, String> describe(AppConfig config) {
    Map<String, String> settings = new LinkedHashMap<>();
    settings.put(ConfigLoader.LINK_TTL, MessageFormatter.duration(config.linkTtl()));
    settings.put(ConfigLoader.DEFAULT_MAX_CLICKS, String.valueOf(config.defaultMaxClicks()));
    settings.put(ConfigLoader.MAX_CLICKS_LIMIT, String.valueOf(config.maxClicksLimit()));
    settings.put(ConfigLoader.CODE_LENGTH, String.valueOf(config.codeLength()));
    settings.put(ConfigLoader.SHORT_DOMAIN, config.shortDomain());
    settings.put(ConfigLoader.MAX_URL_LENGTH, String.valueOf(config.maxUrlLength()));
    settings.put(
        ConfigLoader.CLEANUP_INTERVAL, MessageFormatter.duration(config.cleanupInterval()));
    settings.put(
        ConfigLoader.STORAGE_FILE,
        config.storage().map(path -> path.toAbsolutePath().toString()).orElse("только в памяти"));
    settings.put(
        ConfigLoader.LOG_FILE,
        config.log().map(path -> path.toAbsolutePath().toString()).orElse("отключён"));
    settings.put(ConfigLoader.BROWSER_ENABLED, config.browserEnabled() ? "да" : "нет");
    return settings;
  }
}
