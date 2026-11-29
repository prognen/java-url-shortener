package ru.urlshortener.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class DurationParserTest {

  @ParameterizedTest(name = "{0} = {1} мс")
  @CsvSource({
    "500ms, 500",
    "30s, 30000",
    "15m, 900000",
    "1h, 3600000",
    "1d, 86400000",
    "2 H, 7200000",
    "PT1H30M, 5400000",
    "pt10s, 10000"
  })
  void parsesSupportedFormats(String input, long expectedMillis) {
    assertThat(DurationParser.parse(input)).isEqualTo(Duration.ofMillis(expectedMillis));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"day", "10x", "-5m", "1.5h"})
  void rejectsInvalidValues(String input) {
    assertThatThrownBy(() -> DurationParser.parse(input))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
