package ru.urlshortener.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class ParsedCommandTest {

  @Test
  void splitsNameAndArguments() {
    ParsedCommand parsed = ParsedCommand.parse("  CREATE   https://example.com   5 ");

    assertThat(parsed.name()).isEqualTo("create");
    assertThat(parsed.args()).containsExactly("https://example.com", "5");
  }

  @Test
  void supportsQuotedArguments() {
    assertThat(ParsedCommand.parse("edit x url \"https://a.com/?q=1\" \"\"").args())
        .containsExactly("x", "url", "https://a.com/?q=1", "");
  }

  @Test
  void emptyLineGivesEmptyCommand() {
    assertThat(ParsedCommand.parse("   ").name()).isEmpty();
  }

  @Test
  void unclosedQuoteIsReported() {
    assertThatThrownBy(() -> ParsedCommand.parse("create \"https://a.com"))
        .isInstanceOf(CliException.class)
        .hasMessageContaining("кавычка");
  }

  @Test
  void formatsDurationsForHumans() {
    assertThat(MessageFormatter.duration(Duration.ofHours(24))).isEqualTo("1 д");
    assertThat(MessageFormatter.duration(Duration.ofHours(25).plusMinutes(5))).isEqualTo("1 д 1 ч");
    assertThat(MessageFormatter.duration(Duration.ofMinutes(90))).isEqualTo("1 ч 30 мин");
    assertThat(MessageFormatter.duration(Duration.ofSeconds(45))).isEqualTo("45 с");
    assertThat(MessageFormatter.duration(Duration.ofMillis(300))).isEqualTo("менее 1 с");
    assertThat(MessageFormatter.duration(Duration.ofSeconds(-5))).isEqualTo("0 с");
  }
}
