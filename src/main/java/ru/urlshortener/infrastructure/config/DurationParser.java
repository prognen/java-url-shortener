package ru.urlshortener.infrastructure.config;

import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DurationParser {

  private static final Pattern SIMPLE = Pattern.compile("(\\d{1,9})\\s*(ms|s|m|h|d)");

  private DurationParser() {}

  public static Duration parse(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("значение не задано");
    }
    String normalized = value.strip().toLowerCase(Locale.ROOT);
    Matcher matcher = SIMPLE.matcher(normalized);
    if (matcher.matches()) {
      long amount = Long.parseLong(matcher.group(1));
      return switch (matcher.group(2)) {
        case "ms" -> Duration.ofMillis(amount);
        case "s" -> Duration.ofSeconds(amount);
        case "m" -> Duration.ofMinutes(amount);
        case "h" -> Duration.ofHours(amount);
        default -> Duration.ofDays(amount);
      };
    }
    try {
      return Duration.parse(normalized.toUpperCase(Locale.ROOT));
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException(
          "'" + value + "' не является длительностью (примеры: 30s, 15m, 1h, 1d, PT1H30M)", e);
    }
  }
}
