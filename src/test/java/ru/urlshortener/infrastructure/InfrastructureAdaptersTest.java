package ru.urlshortener.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.LogManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.urlshortener.application.port.BrowserUnavailableException;
import ru.urlshortener.infrastructure.browser.DisabledBrowserOpener;
import ru.urlshortener.infrastructure.logging.LoggingConfigurer;

class InfrastructureAdaptersTest {

  @TempDir Path dir;

  @AfterEach
  void resetLogging() {
    LogManager.getLogManager().reset();
  }

  @Test
  void disabledBrowserExplainsHowToEnableIt() {
    assertThatThrownBy(() -> new DisabledBrowserOpener().open(URI.create("https://example.com")))
        .isInstanceOf(BrowserUnavailableException.class)
        .hasMessageContaining("shortener.browser.enabled");
  }

  @Test
  void loggingWritesEventsToConfiguredFile() throws IOException {
    Path logFile = dir.resolve("logs/test.log");

    assertThat(LoggingConfigurer.configure(logFile)).isTrue();
    System.getLogger("test").log(Level.INFO, "Событие {0}", "проверка");
    System.getLogger("test").log(Level.ERROR, "Сбой", new IllegalStateException("boom"));
    LogManager.getLogManager().reset();

    String content = Files.readString(logFile, StandardCharsets.UTF_8);
    assertThat(content).contains("INFO").contains("Событие проверка").contains("[test]");
    assertThat(content).contains("SEVERE").contains("IllegalStateException: boom");
  }

  @Test
  void loggingCanBeDisabled() {
    assertThat(LoggingConfigurer.configure(null)).isFalse();
  }
}
