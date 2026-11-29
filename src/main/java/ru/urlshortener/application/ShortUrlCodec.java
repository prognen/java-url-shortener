package ru.urlshortener.application;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

public final class ShortUrlCodec {

  private static final Pattern CODE = Pattern.compile("[0-9A-Za-z]{1,64}");
  private static final Pattern HTTP_SCHEME = Pattern.compile("^(?i)https?://");

  private final String domain;

  public ShortUrlCodec(String domain) {
    Objects.requireNonNull(domain, "domain");
    String normalized = stripScheme(domain.strip());
    while (normalized.endsWith("/")) {
      normalized = normalized.substring(0, normalized.length() - 1);
    }
    if (normalized.isEmpty()) {
      throw new IllegalArgumentException("domain must not be blank");
    }
    this.domain = normalized.toLowerCase(Locale.ROOT);
  }

  public String domain() {
    return domain;
  }

  public String toShortUrl(String code) {
    return domain + "/" + code;
  }

  public boolean isShortUrl(String input) {
    return input != null && codeFromShortUrl(input.strip()).isPresent();
  }

  public Optional<String> extractCode(String input) {
    if (input == null || input.isBlank()) {
      return Optional.empty();
    }
    String trimmed = input.strip();
    Optional<String> fromUrl = codeFromShortUrl(trimmed);
    if (fromUrl.isPresent()) {
      return fromUrl;
    }
    return CODE.matcher(trimmed).matches() ? Optional.of(trimmed) : Optional.empty();
  }

  private Optional<String> codeFromShortUrl(String input) {
    String withoutScheme = stripScheme(input);
    String prefix = domain + "/";
    if (!withoutScheme.toLowerCase(Locale.ROOT).startsWith(prefix)) {
      return Optional.empty();
    }
    String code = withoutScheme.substring(prefix.length());
    if (code.endsWith("/")) {
      code = code.substring(0, code.length() - 1);
    }
    return CODE.matcher(code).matches() ? Optional.of(code) : Optional.empty();
  }

  private static String stripScheme(String value) {
    return HTTP_SCHEME.matcher(value).replaceFirst("");
  }
}
