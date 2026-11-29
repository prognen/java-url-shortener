package ru.urlshortener.infrastructure.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;
import ru.urlshortener.infrastructure.generator.RandomCodeGenerator;

public final class ConfigLoader {

  public static final String PREFIX = "shortener.";
  public static final String CONFIG_PATH = "shortener.config";
  public static final String LINK_TTL = "shortener.link.ttl";
  public static final String DEFAULT_MAX_CLICKS = "shortener.link.default-max-clicks";
  public static final String MAX_CLICKS_LIMIT = "shortener.link.max-clicks-limit";
  public static final String CODE_LENGTH = "shortener.code.length";
  public static final String SHORT_DOMAIN = "shortener.short-domain";
  public static final String MAX_URL_LENGTH = "shortener.url.max-length";
  public static final String CLEANUP_INTERVAL = "shortener.cleanup.interval";
  public static final String STORAGE_FILE = "shortener.storage.file";
  public static final String LOG_FILE = "shortener.log.file";
  public static final String BROWSER_ENABLED = "shortener.browser.enabled";

  static final String DEFAULTS_RESOURCE = "/application.properties";
  static final String EXTERNAL_FILE_NAME = "application.properties";

  private static final Pattern DOMAIN =
      Pattern.compile("(?i)(https?://)?[a-z0-9]([a-z0-9.-]*[a-z0-9])?(:\\d{1,5})?/?");
  private static final int MIN_URL_LENGTH = 16;
  private static final int MAX_URL_LENGTH_LIMIT = 65_536;
  private static final Duration MIN_TTL = Duration.ofSeconds(1);

  private final Properties overrides;
  private final Path workingDirectory;

  public ConfigLoader() {
    this(System.getProperties(), Path.of(""));
  }

  public ConfigLoader(Properties overrides, Path workingDirectory) {
    this.overrides = Objects.requireNonNull(overrides, "overrides");
    this.workingDirectory = Objects.requireNonNull(workingDirectory, "workingDirectory");
  }

  public AppConfig load() {
    Properties properties = new Properties();
    loadDefaults(properties);
    externalFile().ifPresent(file -> loadFile(properties, file));
    overrides.stringPropertyNames().stream()
        .filter(name -> name.startsWith(PREFIX))
        .forEach(name -> properties.setProperty(name, overrides.getProperty(name)));
    return fromProperties(properties);
  }

  public Optional<Path> externalFile() {
    String explicit = overrides.getProperty(CONFIG_PATH);
    if (explicit != null && !explicit.isBlank()) {
      Path path = workingDirectory.resolve(explicit.strip());
      if (Files.notExists(path)) {
        throw new ConfigException("Файл конфигурации не найден: " + path.toAbsolutePath());
      }
      return Optional.of(path);
    }
    Path local = workingDirectory.resolve(EXTERNAL_FILE_NAME);
    return Files.isRegularFile(local) ? Optional.of(local) : Optional.empty();
  }

  public static AppConfig fromProperties(Properties properties) {
    Duration ttl = durationValue(properties, LINK_TTL);
    if (ttl.compareTo(MIN_TTL) < 0) {
      throw invalid(LINK_TTL, properties, "время жизни должно быть не меньше 1 секунды");
    }
    int maxClicksLimit = intValue(properties, MAX_CLICKS_LIMIT, 1, Integer.MAX_VALUE);
    int defaultMaxClicks = intValue(properties, DEFAULT_MAX_CLICKS, 1, maxClicksLimit);
    int codeLength =
        intValue(
            properties,
            CODE_LENGTH,
            RandomCodeGenerator.MIN_LENGTH,
            RandomCodeGenerator.MAX_LENGTH);
    String domain = required(properties, SHORT_DOMAIN);
    if (!DOMAIN.matcher(domain).matches()) {
      throw invalid(SHORT_DOMAIN, properties, "ожидается домен, например clck.ru");
    }
    int maxUrlLength = intValue(properties, MAX_URL_LENGTH, MIN_URL_LENGTH, MAX_URL_LENGTH_LIMIT);
    Duration cleanupInterval = durationValue(properties, CLEANUP_INTERVAL);
    return new AppConfig(
        ttl,
        defaultMaxClicks,
        maxClicksLimit,
        codeLength,
        domain,
        maxUrlLength,
        cleanupInterval,
        optionalPath(properties, STORAGE_FILE),
        optionalPath(properties, LOG_FILE),
        booleanValue(properties, BROWSER_ENABLED));
  }

  private static void loadDefaults(Properties target) {
    try (InputStream stream = ConfigLoader.class.getResourceAsStream(DEFAULTS_RESOURCE)) {
      if (stream == null) {
        throw new ConfigException("В сборке отсутствует " + DEFAULTS_RESOURCE);
      }
      try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
        target.load(reader);
      }
    } catch (IOException e) {
      throw new ConfigException("Не удалось прочитать настройки по умолчанию", e);
    }
  }

  private static void loadFile(Properties target, Path file) {
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      target.load(reader);
    } catch (IOException | IllegalArgumentException e) {
      throw new ConfigException("Не удалось прочитать файл конфигурации " + file, e);
    }
  }

  private static String required(Properties properties, String key) {
    String value = properties.getProperty(key);
    if (value == null || value.isBlank()) {
      throw new ConfigException("Не задан обязательный параметр " + key);
    }
    return value.strip();
  }

  private static int intValue(Properties properties, String key, int min, int max) {
    String raw = required(properties, key);
    try {
      int value = Integer.parseInt(raw);
      if (value < min || value > max) {
        throw invalid(key, properties, "допустимый диапазон: от " + min + " до " + max);
      }
      return value;
    } catch (NumberFormatException e) {
      throw invalid(key, properties, "ожидается целое число");
    }
  }

  private static Duration durationValue(Properties properties, String key) {
    try {
      Duration value = DurationParser.parse(required(properties, key));
      if (value.isZero() || value.isNegative()) {
        throw invalid(key, properties, "длительность должна быть положительной");
      }
      return value;
    } catch (IllegalArgumentException e) {
      throw invalid(key, properties, e.getMessage());
    }
  }

  private static boolean booleanValue(Properties properties, String key) {
    String raw = required(properties, key).toLowerCase(Locale.ROOT);
    return switch (raw) {
      case "true", "yes", "on" -> true;
      case "false", "no", "off" -> false;
      default -> throw invalid(key, properties, "ожидается true или false");
    };
  }

  private static Path optionalPath(Properties properties, String key) {
    String raw = properties.getProperty(key);
    return raw == null || raw.isBlank() ? null : Path.of(raw.strip());
  }

  private static ConfigException invalid(String key, Properties properties, String reason) {
    return new ConfigException(
        "Некорректное значение " + key + "='" + properties.getProperty(key) + "': " + reason);
  }
}
