package ru.urlshortener.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.urlshortener.domain.exception.ValidationException;

class UrlValidatorTest {

  private final UrlValidator validator = new UrlValidator(100, "clck.ru");

  @ParameterizedTest(name = "{0} -> {1}")
  @CsvSource({
    "https://www.baeldung.com/java-9-http-client, https://www.baeldung.com/java-9-http-client",
    "http://example.com, http://example.com",
    "HTTPS://Example.COM/Path?q=1#top, HTTPS://Example.COM/Path?q=1#top",
    "example.com/page, https://example.com/page",
    "  ru.stackoverflow.com  , https://ru.stackoverflow.com",
    "http://localhost:8080/api, http://localhost:8080/api",
    "localhost:8080/api, https://localhost:8080/api",
    "http://192.168.0.1/admin, http://192.168.0.1/admin",
    "https://xn--e1afmkfd.xn--p1ai, https://xn--e1afmkfd.xn--p1ai",
    "https://user:pass@example.com:8443/a, https://user:pass@example.com:8443/a"
  })
  void acceptsAndNormalizesValidUrls(String input, String expected) {
    assertThat(validator.normalize(input)).isEqualTo(expected);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   ", "\t"})
  void rejectsMissingUrl(String input) {
    assertThatThrownBy(() -> validator.normalize(input))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("Укажите адрес");
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(
      strings = {
        "ftp://example.com/file",
        "mailto:someone@example.com",
        "javascript:alert(1)",
        "file:///etc/passwd"
      })
  void rejectsUnsupportedSchemes(String input) {
    assertThatThrownBy(() -> validator.normalize(input)).isInstanceOf(ValidationException.class);
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(
      strings = {
        "https://",
        "https://nodot",
        "https://exa_mple.com",
        "https://-bad.com",
        "https://example.c0m",
        "https://example..com",
        "https://example.com:99999",
        "https://exa mple.com",
        "https://example.com/<script>"
      })
  void rejectsMalformedUrls(String input) {
    assertThatThrownBy(() -> validator.normalize(input)).isInstanceOf(ValidationException.class);
  }

  @Test
  void rejectsTooLongUrl() {
    String longUrl = "https://example.com/" + "a".repeat(100);

    assertThatThrownBy(() -> validator.normalize(longUrl))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("максимум 100");
  }

  @Test
  void rejectsServiceOwnShortLinks() {
    assertThatThrownBy(() -> validator.normalize("https://clck.ru/AbC12xY"))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("самого сервиса");
  }

  @Test
  void rejectsTooSmallMaxLength() {
    assertThatThrownBy(() -> new UrlValidator(5, null))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
