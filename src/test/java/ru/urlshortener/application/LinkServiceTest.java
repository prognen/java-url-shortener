package ru.urlshortener.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.urlshortener.domain.LinkStatus;
import ru.urlshortener.domain.Notification;
import ru.urlshortener.domain.NotificationType;
import ru.urlshortener.domain.ShortLink;
import ru.urlshortener.domain.exception.AccessDeniedException;
import ru.urlshortener.domain.exception.CodeGenerationException;
import ru.urlshortener.domain.exception.LinkNotFoundException;
import ru.urlshortener.domain.exception.LinkUnavailableException;
import ru.urlshortener.domain.exception.ValidationException;
import ru.urlshortener.support.TestServices;

class LinkServiceTest {

  private static final String URL = "https://www.baeldung.com/java-9-http-client";

  private final TestServices services = new TestServices();
  private final LinkService links = services.links;
  private final UUID alice = services.users.register().id();
  private final UUID bob = services.users.register().id();

  @Nested
  @DisplayName("Создание коротких ссылок")
  class Creation {

    @Test
    @DisplayName("ссылка получает лимит по умолчанию и системное время жизни")
    void appliesDefaultLimitAndSystemTtl() {
      ShortLink link = links.create(alice, URL, null);

      assertThat(link.code()).hasSize(7).matches("[0-9A-Za-z]+");
      assertThat(link.originalUrl()).isEqualTo(URL);
      assertThat(link.maxClicks()).isEqualTo(TestServices.DEFAULT_LIMIT);
      assertThat(link.clickCount()).isZero();
      assertThat(link.createdAt()).isEqualTo(services.clock.instant());
      assertThat(link.expiresAt()).isEqualTo(services.clock.instant().plus(TestServices.TTL));
      assertThat(services.linkRepository.findByCode(link.code())).contains(link);
    }

    @Test
    @DisplayName("один и тот же URL у разных пользователей даёт разные короткие ссылки")
    void sameUrlForDifferentUsersGivesDifferentCodes() {
      ShortLink aliceLink = links.create(alice, URL, null);
      ShortLink bobLink = links.create(bob, URL, null);

      assertThat(aliceLink.code()).isNotEqualTo(bobLink.code());
      assertThat(aliceLink.ownerId()).isEqualTo(alice);
      assertThat(bobLink.ownerId()).isEqualTo(bob);
    }

    @Test
    @DisplayName("повторное сокращение тем же пользователем создаёт новую ссылку")
    void sameUserCanShortenSameUrlTwice() {
      ShortLink first = links.create(alice, URL, 1);
      services.clock.advance(Duration.ofSeconds(1));
      ShortLink second = links.create(alice, URL, 5);

      assertThat(first.code()).isNotEqualTo(second.code());
      assertThat(links.listOwned(alice)).extracting(ShortLink::maxClicks).containsExactly(1, 5);
    }

    @Test
    @DisplayName("тысяча ссылок на один адрес — все коды уникальны")
    void generatesUniqueCodesAtScale() {
      Set<String> codes = new HashSet<>();
      for (int i = 0; i < 1000; i++) {
        codes.add(links.create(i % 2 == 0 ? alice : bob, URL, null).code());
      }
      assertThat(codes).hasSize(1000);
    }

    @Test
    @DisplayName("при коллизии кода генерируется новый")
    void retriesOnCollision() {
      Iterator<String> codes = List.of("SAME001", "SAME001", "OTHER02").iterator();
      TestServices fixed = new TestServices(Duration.ofHours(1), codes::next);
      UUID owner = fixed.users.register().id();

      ShortLink first = fixed.links.create(owner, URL, null);
      ShortLink second = fixed.links.create(owner, URL, null);

      assertThat(first.code()).isEqualTo("SAME001");
      assertThat(second.code()).isEqualTo("OTHER02");
    }

    @Test
    @DisplayName("если уникальный код не найден, выбрасывается понятная ошибка")
    void failsWhenCodeSpaceExhausted() {
      TestServices fixed = new TestServices(Duration.ofHours(1), () -> "ONLY001");
      UUID owner = fixed.users.register().id();
      fixed.links.create(owner, URL, null);

      assertThatThrownBy(() -> fixed.links.create(owner, URL, null))
          .isInstanceOf(CodeGenerationException.class)
          .hasMessageContaining(String.valueOf(LinkService.MAX_GENERATION_ATTEMPTS));
    }

    @ParameterizedTest(name = "лимит {0} отклоняется")
    @ValueSource(ints = {0, -1, TestServices.MAX_LIMIT + 1})
    void rejectsLimitOutsideBounds(int limit) {
      assertThatThrownBy(() -> links.create(alice, URL, limit))
          .isInstanceOf(ValidationException.class)
          .hasMessageContaining("от 1 до " + TestServices.MAX_LIMIT);
      assertThat(services.linkRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("некорректный URL не сохраняется")
    void invalidUrlIsNotSaved() {
      assertThatThrownBy(() -> links.create(alice, "ftp://example.com", null))
          .isInstanceOf(ValidationException.class);
      assertThat(services.linkRepository.findAll()).isEmpty();
    }
  }

  @Nested
  @DisplayName("Лимит переходов")
  class ClickLimit {

    @Test
    @DisplayName("каждый переход увеличивает счётчик")
    void countsEveryClick() {
      ShortLink link = links.create(alice, URL, 5);

      links.follow(link.code());
      ShortLink afterSecond = links.follow(link.code());

      assertThat(afterSecond.clickCount()).isEqualTo(2);
      assertThat(afterSecond.remainingClicks()).isEqualTo(3);
    }

    @Test
    @DisplayName("после исчерпания лимита переход блокируется")
    void blocksWhenLimitExhausted() {
      ShortLink link = links.create(alice, URL, 3);
      for (int i = 0; i < 3; i++) {
        links.follow(link.code());
      }

      assertThatThrownBy(() -> links.follow(link.code()))
          .isInstanceOfSatisfying(
              LinkUnavailableException.class,
              e -> assertThat(e.reason()).isEqualTo(LinkStatus.LIMIT_REACHED));
      assertThat(services.linkRepository.findByCode(link.code()).orElseThrow().clickCount())
          .isEqualTo(3);
    }

    @Test
    @DisplayName("владелец получает ровно одно уведомление об исчерпании лимита")
    void notifiesOwnerOnceWhenLimitExhausted() {
      ShortLink link = links.create(alice, URL, 2);
      links.follow(link.code());
      links.follow(link.code());
      for (int i = 0; i < 3; i++) {
        assertThatThrownBy(() -> links.follow(link.code()))
            .isInstanceOf(LinkUnavailableException.class);
      }

      List<Notification> inbox = services.notifications.history(alice);
      assertThat(inbox).hasSize(1);
      assertThat(inbox.getFirst().type()).isEqualTo(NotificationType.LIMIT_REACHED);
      assertThat(inbox.getFirst().linkCode()).isEqualTo(link.code());
      assertThat(services.notifications.history(bob)).isEmpty();
    }

    @Test
    @DisplayName("параллельные переходы не превышают лимит")
    void concurrentClicksNeverExceedLimit() throws Exception {
      int limit = 25;
      ShortLink link = links.create(alice, URL, limit);
      int threads = 8;
      int attemptsPerThread = 20;
      ExecutorService pool = Executors.newFixedThreadPool(threads);
      CountDownLatch start = new CountDownLatch(1);
      List<Future<Integer>> results = new ArrayList<>();
      for (int t = 0; t < threads; t++) {
        results.add(
            pool.submit(() -> {
              start.await();
              int successes = 0;
              for (int i = 0; i < attemptsPerThread; i++) {
                try {
                  links.follow(link.code());
                  successes++;
                } catch (LinkUnavailableException e) {
                  assertThat(e.reason()).isEqualTo(LinkStatus.LIMIT_REACHED);
                }
              }
              return successes;
            }));
      }
      start.countDown();
      int total = 0;
      for (Future<Integer> result : results) {
        total += result.get(10, TimeUnit.SECONDS);
      }
      pool.shutdown();

      assertThat(total).isEqualTo(limit);
      assertThat(services.linkRepository.findByCode(link.code()).orElseThrow().clickCount())
          .isEqualTo(limit);
      assertThat(services.notifications.history(alice)).hasSize(1);
    }

    @Test
    @DisplayName("неизвестный код — ошибка «не найдена»")
    void unknownCodeIsNotFound() {
      assertThatThrownBy(() -> links.follow("NoSuch1"))
          .isInstanceOfSatisfying(
              LinkNotFoundException.class, e -> assertThat(e.code()).isEqualTo("NoSuch1"));
    }
  }

  @Nested
  @DisplayName("Время жизни и автоудаление")
  class Expiration {

    @Test
    @DisplayName("TTL 1 час: после истечения ссылка удаляется и владелец уведомлён")
    void expiresAfterOneHour() {
      TestServices hourly = new TestServices(Duration.ofHours(1));
      UUID owner = hourly.users.register().id();
      ShortLink link = hourly.links.create(owner, URL, null);

      hourly.clock.advance(Duration.ofMinutes(59));
      hourly.links.follow(link.code());
      hourly.clock.advance(Duration.ofMinutes(1));

      assertThatThrownBy(() -> hourly.links.follow(link.code()))
          .isInstanceOfSatisfying(
              LinkUnavailableException.class,
              e -> assertThat(e.reason()).isEqualTo(LinkStatus.EXPIRED));
      assertThat(hourly.linkRepository.findByCode(link.code())).isEmpty();
      assertThat(hourly.notifications.history(owner))
          .singleElement()
          .satisfies(n -> assertThat(n.type()).isEqualTo(NotificationType.EXPIRED));
      assertThatThrownBy(() -> hourly.links.follow(link.code()))
          .isInstanceOf(LinkNotFoundException.class);
    }

    @Test
    @DisplayName("TTL сутки: фоновая очистка удаляет только «протухшие» ссылки")
    void removeExpiredDeletesOnlyStaleLinks() {
      ShortLink morning = links.create(alice, URL, null);
      services.clock.advance(Duration.ofHours(12));
      ShortLink evening = links.create(bob, "https://ru.stackoverflow.com", null);

      services.clock.advance(Duration.ofHours(12));
      List<ShortLink> firstPass = links.removeExpired();

      assertThat(firstPass).extracting(ShortLink::code).containsExactly(morning.code());
      assertThat(services.linkRepository.findAll())
          .extracting(ShortLink::code)
          .containsExactly(evening.code());

      services.clock.advance(Duration.ofHours(12));
      assertThat(links.removeExpired()).extracting(ShortLink::code).containsExactly(evening.code());
      assertThat(services.linkRepository.findAll()).isEmpty();
      assertThat(services.notifications.history(alice)).hasSize(1);
      assertThat(services.notifications.history(bob)).hasSize(1);
    }

    @Test
    @DisplayName("повторная очистка не дублирует уведомления")
    void repeatedCleanupDoesNotDuplicateNotifications() {
      links.create(alice, URL, null);
      services.clock.advance(TestServices.TTL);

      links.removeExpired();
      links.removeExpired();

      assertThat(services.notifications.history(alice)).hasSize(1);
    }

    @Test
    @DisplayName("список ссылок не содержит истёкших")
    void listDoesNotShowExpiredLinks() {
      links.create(alice, URL, null);
      services.clock.advance(TestServices.TTL.plusSeconds(1));

      assertThat(links.listOwned(alice)).isEmpty();
    }
  }

  @Nested
  @DisplayName("Права владельца")
  class Ownership {

    @Test
    @DisplayName("пользователь видит только свои ссылки")
    void listIsIsolatedPerUser() {
      links.create(alice, URL, null);
      links.create(alice, "https://example.com", null);
      links.create(bob, URL, null);

      assertThat(links.listOwned(alice)).hasSize(2).allMatch(l -> l.isOwnedBy(alice));
      assertThat(links.listOwned(bob)).hasSize(1).allMatch(l -> l.isOwnedBy(bob));
    }

    @Test
    @DisplayName("владелец меняет лимит, чужой пользователь — нет")
    void onlyOwnerCanChangeLimit() {
      ShortLink link = links.create(alice, URL, 5);

      assertThatThrownBy(() -> links.updateMaxClicks(bob, link.code(), 50))
          .isInstanceOf(AccessDeniedException.class);
      assertThat(links.updateMaxClicks(alice, link.code(), 50).maxClicks()).isEqualTo(50);
    }

    @Test
    @DisplayName("увеличение лимита снова открывает заблокированную ссылку")
    void raisingLimitReactivatesLink() {
      ShortLink link = links.create(alice, URL, 1);
      links.follow(link.code());

      links.updateMaxClicks(alice, link.code(), 2);

      assertThat(links.follow(link.code()).clickCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("новый лимит не может быть меньше уже совершённых переходов")
    void limitCannotDropBelowClicks() {
      ShortLink link = links.create(alice, URL, 5);
      links.follow(link.code());
      links.follow(link.code());

      assertThatThrownBy(() -> links.updateMaxClicks(alice, link.code(), 2))
          .isInstanceOf(ValidationException.class)
          .hasMessageContaining("(2)");
      assertThatThrownBy(() -> links.updateMaxClicks(alice, link.code(), 0))
          .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("владелец меняет исходный адрес с валидацией")
    void ownerChangesOriginalUrl() {
      ShortLink link = links.create(alice, URL, 5);

      assertThatThrownBy(() -> links.updateOriginalUrl(bob, link.code(), "https://evil.com"))
          .isInstanceOf(AccessDeniedException.class);
      assertThatThrownBy(() -> links.updateOriginalUrl(alice, link.code(), "not a url"))
          .isInstanceOf(ValidationException.class);
      assertThat(links.updateOriginalUrl(alice, link.code(), "example.org").originalUrl())
          .isEqualTo("https://example.org");
    }

    @Test
    @DisplayName("удалить ссылку может только владелец")
    void onlyOwnerCanDelete() {
      ShortLink link = links.create(alice, URL, 5);

      assertThatThrownBy(() -> links.delete(bob, link.code()))
          .isInstanceOf(AccessDeniedException.class);
      assertThat(services.linkRepository.existsByCode(link.code())).isTrue();

      links.delete(alice, link.code());
      assertThat(services.linkRepository.existsByCode(link.code())).isFalse();
    }

    @Test
    @DisplayName("подробности о чужой ссылке недоступны")
    void cannotInspectForeignLink() {
      ShortLink link = links.create(alice, URL, 5);

      assertThatThrownBy(() -> links.getOwned(bob, link.code()))
          .isInstanceOf(AccessDeniedException.class);
      assertThat(links.getOwned(alice, link.code())).isEqualTo(link);
    }

    @Test
    @DisplayName("редактирование истёкшей ссылки невозможно")
    void cannotEditExpiredLink() {
      ShortLink link = links.create(alice, URL, 5);
      services.clock.advance(TestServices.TTL);

      assertThatThrownBy(() -> links.updateMaxClicks(alice, link.code(), 10))
          .isInstanceOf(LinkUnavailableException.class);
      assertThat(services.linkRepository.findAll()).isEmpty();
    }
  }
}
