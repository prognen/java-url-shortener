package ru.urlshortener.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConfigLoaderTest {

  @TempDir Path workDir;

  private AppConfig load(Properties overrides) {
    return new ConfigLoader(overrides, workDir).load();
  }

  @Test
  void loadsDefaultsFromBundledFile() {
    AppConfig config = load(new Properties());

    assertThat(config.linkTtl()).isEqualTo(Duration.ofHours(24));
    assertThat(config.defaultMaxClicks()).isEqualTo(10);
    assertThat(config.maxClicksLimit()).isEqualTo(1000);
    assertThat(config.codeLength()).isEqualTo(7);
    assertThat(config.shortDomain()).isEqualTo("clck.ru");
    assertThat(config.maxUrlLength()).isEqualTo(2048);
    assertThat(config.cleanupInterval()).isEqualTo(Duration.ofSeconds(30));
    assertThat(config.storageFile()).isEqualTo(Path.of("data/shortener-data.json"));
    assertThat(config.logFile()).isEqualTo(Path.of("logs/shortener.log"));
    assertThat(config.browserEnabled()).isTrue();
    assertThat(config.linkPolicy().ttl()).isEqualTo(Duration.ofHours(24));
  }

  @Test
  void externalFileInWorkingDirectoryOverridesDefaults() throws IOException {
    Files.writeString(
        workDir.resolve("application.properties"),
        "shortener.link.ttl=1h\nshortener.short-domain=sho.rt\nshortener.storage.file=\n",
        StandardCharsets.UTF_8);

    AppConfig config = load(new Properties());

    assertThat(config.linkTtl()).isEqualTo(Duration.ofHours(1));
    assertThat(config.shortDomain()).isEqualTo("sho.rt");
    assertThat(config.storage()).isEmpty();
    assertThat(config.defaultMaxClicks()).isEqualTo(10);
  }

  @Test
  void explicitConfigPathAndSystemPropertiesHavePriority() throws IOException {
    Path custom = workDir.resolve("custom.properties");
    Files.writeString(custom, "shortener.link.ttl=2h\nshortener.code.length=9\n");
    Properties overrides = new Properties();
    overrides.setProperty(ConfigLoader.CONFIG_PATH, custom.toString());
    overrides.setProperty(ConfigLoader.LINK_TTL, "15m");
    overrides.setProperty("unrelated.property", "ignored");

    AppConfig config = load(overrides);

    assertThat(config.linkTtl()).isEqualTo(Duration.ofMinutes(15));
    assertThat(config.codeLength()).isEqualTo(9);
  }

  @Test
  void missingExplicitConfigFileIsReported() {
    Properties overrides = new Properties();
    overrides.setProperty(ConfigLoader.CONFIG_PATH, "nope.properties");

    assertThatThrownBy(() -> load(overrides))
        .isInstanceOf(ConfigException.class)
        .hasMessageContaining("не найден");
  }

  @ParameterizedTest(name = "{0}={1}")
  @CsvSource({
    "shortener.link.ttl, abc",
    "shortener.link.ttl, 500ms",
    "shortener.link.ttl, 0s",
    "shortener.link.default-max-clicks, 0",
    "shortener.link.default-max-clicks, 5000",
    "shortener.link.max-clicks-limit, many",
    "shortener.code.length, 3",
    "shortener.short-domain, bad domain",
    "shortener.url.max-length, 10",
    "shortener.cleanup.interval, -1s",
    "shortener.browser.enabled, maybe"
  })
  void rejectsInvalidValuesWithKeyInMessage(String key, String value) {
    Properties overrides = new Properties();
    overrides.setProperty(key, value);

    assertThatThrownBy(() -> load(overrides))
        .isInstanceOf(ConfigException.class)
        .hasMessageContaining(key);
  }

  @Test
  void blankRequiredValueIsReported() {
    Properties overrides = new Properties();
    overrides.setProperty(ConfigLoader.SHORT_DOMAIN, " ");

    assertThatThrownBy(() -> load(overrides))
        .isInstanceOf(ConfigException.class)
        .hasMessageContaining("обязательный");
  }

  @Test
  void acceptsBooleanSynonymsAndEmptyLogFile() {
    Properties overrides = new Properties();
    overrides.setProperty(ConfigLoader.BROWSER_ENABLED, "off");
    overrides.setProperty(ConfigLoader.LOG_FILE, "");

    AppConfig config = load(overrides);

    assertThat(config.browserEnabled()).isFalse();
    assertThat(config.log()).isEmpty();
  }
}
