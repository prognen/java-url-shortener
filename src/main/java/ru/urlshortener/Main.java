package ru.urlshortener;

import java.io.BufferedReader;
import java.io.Console;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.time.Clock;
import ru.urlshortener.application.port.BrowserOpener;
import ru.urlshortener.cli.Terminal;
import ru.urlshortener.infrastructure.browser.DesktopBrowserOpener;
import ru.urlshortener.infrastructure.browser.DisabledBrowserOpener;
import ru.urlshortener.infrastructure.config.AppConfig;
import ru.urlshortener.infrastructure.config.ConfigException;
import ru.urlshortener.infrastructure.config.ConfigLoader;
import ru.urlshortener.infrastructure.logging.LoggingConfigurer;
import ru.urlshortener.infrastructure.persistence.StorageException;

public final class Main {

  private Main() {}

  public static void main(String[] args) {
    AppConfig config;
    try {
      config = new ConfigLoader().load();
    } catch (ConfigException e) {
      System.err.println("Ошибка конфигурации: " + e.getMessage());
      System.exit(2);
      return;
    }
    LoggingConfigurer.configure(config.logFile());
    BrowserOpener browser =
        config.browserEnabled() ? new DesktopBrowserOpener() : new DisabledBrowserOpener();
    BufferedReader in = new BufferedReader(new InputStreamReader(System.in, inputCharset()));
    Terminal terminal = new Terminal(in, System.out);
    try (Application application =
        Application.create(config, Clock.systemDefaultZone(), browser, terminal)) {
      Runtime.getRuntime().addShutdownHook(new Thread(application::close, "shutdown"));
      application.startBackgroundCleanup();
      application.run();
    } catch (StorageException e) {
      System.err.println("Ошибка хранилища: " + e.getMessage());
      System.exit(3);
    }
  }

  private static Charset inputCharset() {
    String stdin = System.getProperty("stdin.encoding");
    if (stdin != null && Charset.isSupported(stdin)) {
      return Charset.forName(stdin);
    }
    Console console = System.console();
    return console != null ? console.charset() : Charset.defaultCharset();
  }
}
