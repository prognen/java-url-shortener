package ru.urlshortener.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ShortUrlCodecTest {

  private final ShortUrlCodec codec = new ShortUrlCodec("clck.ru");

  @Test
  void buildsShortUrl() {
    assertThat(codec.toShortUrl("3DZHeG")).isEqualTo("clck.ru/3DZHeG");
  }

  @Test
  void normalizesConfiguredDomain() {
    ShortUrlCodec custom = new ShortUrlCodec(" https://Short.Link/ ");

    assertThat(custom.domain()).isEqualTo("short.link");
    assertThat(custom.toShortUrl("abc")).isEqualTo("short.link/abc");
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(
      strings = {
        "clck.ru/3DZHeG",
        "CLCK.RU/3DZHeG",
        "https://clck.ru/3DZHeG",
        "http://clck.ru/3DZHeG/",
        "  clck.ru/3DZHeG  ",
        "3DZHeG"
      })
  void extractsCodeFromSupportedForms(String input) {
    assertThat(codec.extractCode(input)).contains("3DZHeG");
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(
      strings = {
        "",
        "other.ru/3DZHeG",
        "clck.ru/",
        "clck.ru/abc/def",
        "clck.ru/abc?x=1",
        "with space",
        "привет"
      })
  void rejectsForeignOrMalformedInput(String input) {
    assertThat(codec.extractCode(input)).isEmpty();
  }

  @Test
  void recognizesOnlyFullShortUrlsAsDirectInput() {
    assertThat(codec.isShortUrl("clck.ru/3DZHeG")).isTrue();
    assertThat(codec.isShortUrl("https://clck.ru/3DZHeG")).isTrue();
    assertThat(codec.isShortUrl("3DZHeG")).isFalse();
    assertThat(codec.isShortUrl("list")).isFalse();
    assertThat(codec.isShortUrl(null)).isFalse();
    assertThat(codec.extractCode(null)).isEmpty();
  }

  @Test
  void rejectsBlankDomain() {
    assertThatThrownBy(() -> new ShortUrlCodec("https:///"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
