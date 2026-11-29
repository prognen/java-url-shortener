package ru.urlshortener.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShortLinkTest {

  private static final Instant CREATED = Instant.parse("2026-11-29T10:00:00Z");
  private static final Instant EXPIRES = CREATED.plus(Duration.ofHours(1));
  private static final UUID OWNER = UUID.randomUUID();

  private static ShortLink link(int maxClicks, int clicks) {
    return new ShortLink(
        "AbC12xY", "https://example.com", OWNER, CREATED, EXPIRES, maxClicks, clicks);
  }

  @Test
  void activeUntilExpirationMoment() {
    ShortLink link = link(3, 0);

    assertThat(link.status(EXPIRES.minusMillis(1))).isEqualTo(LinkStatus.ACTIVE);
    assertThat(link.status(EXPIRES)).isEqualTo(LinkStatus.EXPIRED);
    assertThat(link.isExpired(EXPIRES.plusSeconds(1))).isTrue();
  }

  @Test
  void limitReachedWhenClicksEqualMaximum() {
    ShortLink link = link(2, 1).withClick();

    assertThat(link.clickCount()).isEqualTo(2);
    assertThat(link.isLimitReached()).isTrue();
    assertThat(link.remainingClicks()).isZero();
    assertThat(link.status(CREATED)).isEqualTo(LinkStatus.LIMIT_REACHED);
  }

  @Test
  void expirationHasPriorityOverLimit() {
    assertThat(link(1, 1).status(EXPIRES)).isEqualTo(LinkStatus.EXPIRED);
  }

  @Test
  void copiesKeepIdentityAndCounters() {
    ShortLink original = link(5, 2);

    ShortLink updated = original.withMaxClicks(7).withOriginalUrl("https://example.org");

    assertThat(updated.code()).isEqualTo(original.code());
    assertThat(updated.clickCount()).isEqualTo(2);
    assertThat(updated.maxClicks()).isEqualTo(7);
    assertThat(updated.originalUrl()).isEqualTo("https://example.org");
    assertThat(updated.isOwnedBy(OWNER)).isTrue();
    assertThat(updated.isOwnedBy(UUID.randomUUID())).isFalse();
  }

  @Test
  void rejectsInvalidState() {
    assertThatThrownBy(() -> link(0, 0)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> link(1, -1)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> new ShortLink(" ", "https://example.com", OWNER, CREATED, EXPIRES, 1, 0))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> new ShortLink("a", "https://example.com", OWNER, CREATED, CREATED, 1, 0))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
