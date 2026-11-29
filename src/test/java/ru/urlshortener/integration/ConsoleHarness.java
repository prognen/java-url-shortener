package ru.urlshortener.integration;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ru.urlshortener.Application;
import ru.urlshortener.cli.Terminal;
import ru.urlshortener.infrastructure.config.AppConfig;
import ru.urlshortener.infrastructure.config.ConfigLoader;
import ru.urlshortener.support.MutableClock;
import ru.urlshortener.support.RecordingBrowserOpener;

final class ConsoleHarness implements AutoCloseable {

  private static final Pattern SHORT_URL = Pattern.compile("создана: (clck\\.ru/[0-9A-Za-z]+)");
  private static final Pattern USER_ID = Pattern.compile("UUID: ([0-9a-f-]{36})");

  final MutableClock clock;
  final RecordingBrowserOpener browser = new RecordingBrowserOpener();
  final Application app;
  private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

  ConsoleHarness(AppConfig config, MutableClock clock, String input) {
    this.clock = clock;
    PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
    Terminal terminal = new Terminal(new BufferedReader(new StringReader(input)), out);
    this.app = Application.create(config, clock, browser, terminal);
  }

  static AppConfig config(Path storage, String ttl) {
    Properties overrides = new Properties();
    overrides.setProperty(ConfigLoader.LINK_TTL, ttl);
    overrides.setProperty(
        ConfigLoader.STORAGE_FILE, storage == null ? "" : storage.toAbsolutePath().toString());
    overrides.setProperty(ConfigLoader.LOG_FILE, "");
    return new ConfigLoader(overrides, Path.of("does-not-exist")).load();
  }

  String run(String command) {
    int start = buffer.size();
    app.console().execute(command);
    return buffer.toString(StandardCharsets.UTF_8).substring(textLength(start));
  }

  private int textLength(int byteOffset) {
    byte[] bytes = buffer.toByteArray();
    return new String(bytes, 0, byteOffset, StandardCharsets.UTF_8).length();
  }

  String output() {
    return buffer.toString(StandardCharsets.UTF_8);
  }

  static String shortUrl(String output) {
    Matcher matcher = SHORT_URL.matcher(output);
    if (!matcher.find()) {
      throw new AssertionError("В выводе нет короткой ссылки:\n" + output);
    }
    return matcher.group(1);
  }

  static UUID userId(String output) {
    Matcher matcher = USER_ID.matcher(output);
    if (!matcher.find()) {
      throw new AssertionError("В выводе нет UUID:\n" + output);
    }
    return UUID.fromString(matcher.group(1));
  }

  @Override
  public void close() {
    app.close();
  }
}
