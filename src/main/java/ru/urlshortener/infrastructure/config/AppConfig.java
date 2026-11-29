package ru.urlshortener.infrastructure.config;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import ru.urlshortener.application.LinkPolicy;

public record AppConfig(
    Duration linkTtl,
    int defaultMaxClicks,
    int maxClicksLimit,
    int codeLength,
    String shortDomain,
    int maxUrlLength,
    Duration cleanupInterval,
    Path storageFile,
    Path logFile,
    boolean browserEnabled) {

  public AppConfig {
    Objects.requireNonNull(linkTtl, "linkTtl");
    Objects.requireNonNull(shortDomain, "shortDomain");
    Objects.requireNonNull(cleanupInterval, "cleanupInterval");
  }

  public LinkPolicy linkPolicy() {
    return new LinkPolicy(linkTtl, defaultMaxClicks, maxClicksLimit);
  }

  public Optional<Path> storage() {
    return Optional.ofNullable(storageFile);
  }

  public Optional<Path> log() {
    return Optional.ofNullable(logFile);
  }

  public AppConfig withStorageFile(Path newStorageFile) {
    return new AppConfig(
        linkTtl,
        defaultMaxClicks,
        maxClicksLimit,
        codeLength,
        shortDomain,
        maxUrlLength,
        cleanupInterval,
        newStorageFile,
        logFile,
        browserEnabled);
  }

  public AppConfig withLinkTtl(Duration newLinkTtl) {
    return new AppConfig(
        newLinkTtl,
        defaultMaxClicks,
        maxClicksLimit,
        codeLength,
        shortDomain,
        maxUrlLength,
        cleanupInterval,
        storageFile,
        logFile,
        browserEnabled);
  }
}
