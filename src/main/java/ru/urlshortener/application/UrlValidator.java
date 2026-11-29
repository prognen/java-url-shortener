package ru.urlshortener.application;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ru.urlshortener.domain.exception.ValidationException;

public final class UrlValidator {

  private static final Pattern SCHEME_PREFIX = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*://");
  private static final Pattern OPAQUE_SCHEME =
      Pattern.compile("^([a-zA-Z][a-zA-Z0-9+.-]*):(?!\\d)");
  private static final int MAX_PORT = 65_535;
  private static final Pattern DOMAIN_LABEL = Pattern.compile("[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?");
  private static final Pattern TOP_LEVEL_DOMAIN =
      Pattern.compile("[a-z]{2,63}|xn--[a-z0-9-]{1,59}");
  private static final Pattern IPV4 =
      Pattern.compile(
          "((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)");
  private static final Set<String> SUPPORTED_SCHEMES = Set.of("http", "https");
  private static final int MIN_MAX_LENGTH = 16;

  private final int maxLength;
  private final String serviceDomain;

  public UrlValidator(int maxLength, String serviceDomain) {
    if (maxLength < MIN_MAX_LENGTH) {
      throw new IllegalArgumentException("maxLength must be at least " + MIN_MAX_LENGTH);
    }
    this.maxLength = maxLength;
    this.serviceDomain =
        Optional.ofNullable(serviceDomain).map(d -> d.toLowerCase(Locale.ROOT)).orElse(null);
  }

  public String normalize(String rawUrl) {
    if (rawUrl == null || rawUrl.isBlank()) {
      throw new ValidationException("Укажите адрес, который нужно сократить");
    }
    String candidate = rawUrl.strip();
    if (candidate.chars().anyMatch(Character::isWhitespace)) {
      throw new ValidationException("Адрес не должен содержать пробелов");
    }
    if (!SCHEME_PREFIX.matcher(candidate).find()) {
      Matcher opaqueScheme = OPAQUE_SCHEME.matcher(candidate);
      if (opaqueScheme.find()) {
        throw unsupportedScheme(opaqueScheme.group(1));
      }
      candidate = "https://" + candidate;
    }
    if (candidate.length() > maxLength) {
      throw new ValidationException(
          "Адрес слишком длинный: "
              + candidate.length()
              + " символов (максимум "
              + maxLength
              + ")");
    }
    URI uri = parse(candidate);
    String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
    if (!SUPPORTED_SCHEMES.contains(scheme)) {
      throw unsupportedScheme(uri.getScheme());
    }
    String host = uri.getHost();
    if (host == null || !isValidHost(host.toLowerCase(Locale.ROOT))) {
      throw new ValidationException(
          "В адресе не указан корректный домен (пример: https://example.com/page)");
    }
    if (uri.getPort() > MAX_PORT) {
      throw new ValidationException(
          "Некорректный порт " + uri.getPort() + ": допустимо от 0 до " + MAX_PORT);
    }
    if (host.equalsIgnoreCase(serviceDomain)) {
      throw new ValidationException("Нельзя сократить короткую ссылку самого сервиса");
    }
    return candidate;
  }

  private static ValidationException unsupportedScheme(String scheme) {
    return new ValidationException(
        "Схема '" + scheme + "' не поддерживается: используйте http:// или https://");
  }

  private static URI parse(String candidate) {
    try {
      return new URI(candidate);
    } catch (URISyntaxException e) {
      throw new ValidationException(
          "Некорректный адрес: недопустимый символ в позиции " + (e.getIndex() + 1));
    }
  }

  private static boolean isValidHost(String host) {
    if (host.equals("localhost") || IPV4.matcher(host).matches()) {
      return true;
    }
    if (host.startsWith("[") && host.endsWith("]")) {
      return true;
    }
    String[] labels = host.split("\\.", -1);
    if (labels.length < 2 || host.length() > 253) {
      return false;
    }
    for (String label : labels) {
      if (!DOMAIN_LABEL.matcher(label).matches()) {
        return false;
      }
    }
    return TOP_LEVEL_DOMAIN.matcher(labels[labels.length - 1]).matches();
  }
}
