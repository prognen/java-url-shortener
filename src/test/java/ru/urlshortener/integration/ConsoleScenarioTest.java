package ru.urlshortener.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.urlshortener.support.MutableClock;

@DisplayName("Сценарии из ТЗ через консольный интерфейс")
class ConsoleScenarioTest {

  private static final String URL = "https://www.baeldung.com/java-9-http-client";

  @TempDir Path dir;

  private ConsoleHarness console;

  private ConsoleHarness start(String ttl) {
    return start(ttl, "");
  }

  private ConsoleHarness start(String ttl, String input) {
    console =
        new ConsoleHarness(
            ConsoleHarness.config(dir.resolve("data.json"), ttl),
            MutableClock.startingAt("2026-11-29T10:00:00Z"),
            input);
    return console;
  }

  @AfterEach
  void tearDown() {
    if (console != null) {
      console.close();
    }
  }

  @Test
  @DisplayName("один URL у разных пользователей — разные короткие ссылки и разные UUID")
  void sameUrlByDifferentUsersGivesUniqueLinks() {
    ConsoleHarness c = start("24h");

    String first = c.run("create " + URL);
    c.run("logout");
    String second = c.run("create " + URL);

    assertThat(ConsoleHarness.shortUrl(first)).isNotEqualTo(ConsoleHarness.shortUrl(second));
    assertThat(ConsoleHarness.userId(first)).isNotEqualTo(ConsoleHarness.userId(second));
    assertThat(c.run("list"))
        .contains(ConsoleHarness.shortUrl(second))
        .doesNotContain(ConsoleHarness.shortUrl(first));
  }

  @Test
  @DisplayName("UUID выдаётся при первом create и используется для следующих ссылок")
  void uuidIsIssuedOnFirstCreateAndReused() {
    ConsoleHarness c = start("24h");

    assertThat(c.run("whoami")).contains("UUID ещё не выдан");
    String first = c.run("create " + URL);
    String second = c.run("create https://ru.stackoverflow.com");

    UUID userId = ConsoleHarness.userId(first);
    assertThat(second).doesNotContain("Вам присвоен UUID");
    assertThat(c.run("whoami")).contains(userId.toString()).contains("активных ссылок: 2");
    assertThat(c.run("list")).contains("Ваши ссылки (2)");
  }

  @Test
  @DisplayName("переход открывает исходный адрес в браузере, лимит блокирует лишние переходы")
  void clickLimitBlocksRedirect() {
    ConsoleHarness c = start("24h");
    String shortUrl = ConsoleHarness.shortUrl(c.run("create " + URL + " 2"));

    assertThat(c.run("open " + shortUrl)).contains("переход 1 из 2").contains("открыт в браузере");
    String last = c.run(shortUrl);
    String blocked = c.run("open " + shortUrl);

    assertThat(last).contains("последний доступный переход");
    assertThat(last).contains("[Уведомление] Лимит переходов по ссылке " + shortUrl + " исчерпан");
    assertThat(blocked).contains("недоступна: исчерпан лимит переходов (2 из 2)");
    assertThat(c.browser.opened()).containsExactly(URI.create(URL), URI.create(URL));
  }

  @Test
  @DisplayName("чужой пользователь исчерпал лимит — автор узнаёт об этом при входе")
  void ownerIsNotifiedLaterWhenSomeoneElseExhaustsLimit() {
    ConsoleHarness c = start("24h");
    String created = c.run("create " + URL + " 1");
    String shortUrl = ConsoleHarness.shortUrl(created);
    UUID owner = ConsoleHarness.userId(created);
    c.run("logout");

    String visitor = c.run(shortUrl);
    assertThat(visitor).doesNotContain("[Уведомление]");
    assertThat(c.run(shortUrl)).contains("Попросите автора ссылки создать новую");

    String login = c.run("login " + owner);
    assertThat(login).contains("[Уведомление] Лимит переходов по ссылке " + shortUrl);
    assertThat(c.run("list")).doesNotContain("[Уведомление]");
    assertThat(c.run("notifications")).contains("лимит переходов исчерпан");
  }

  @ParameterizedTest(name = "TTL {0}")
  @CsvSource({"1h, 3600", "24h, 86400"})
  @DisplayName("ссылка работает до конца TTL и становится недоступной после него")
  void linkExpiresAfterTtl(String ttl, long seconds) {
    ConsoleHarness c = start(ttl);
    String shortUrl = ConsoleHarness.shortUrl(c.run("create " + URL));

    c.clock.advance(Duration.ofSeconds(seconds - 1));
    assertThat(c.run(shortUrl)).contains("открыт в браузере");

    c.clock.advance(Duration.ofSeconds(1));
    String expired = c.run(shortUrl);

    assertThat(expired).contains("недоступна: истёк срок её жизни");
    assertThat(expired).contains("[Уведомление] Срок жизни ссылки " + shortUrl + " истёк");
    assertThat(c.run("list")).contains("нет активных ссылок");
    assertThat(c.run(shortUrl)).contains("не найдена");
  }

  @Test
  @DisplayName("фоновая очистка удаляет «протухшие» ссылки и уведомляет автора")
  void backgroundCleanupDeletesExpiredLinks() {
    ConsoleHarness c = start("1h");
    String shortUrl = ConsoleHarness.shortUrl(c.run("create " + URL));
    c.clock.advance(Duration.ofHours(1));

    assertThat(c.app.links().removeExpired()).hasSize(1);

    String next = c.run("whoami");
    assertThat(next).contains("[Уведомление] Срок жизни ссылки " + shortUrl + " истёк");
    assertThat(next).contains("активных ссылок: 0");
  }

  @Test
  @DisplayName("редактировать и удалять ссылку может только её автор")
  void onlyOwnerCanEditOrDelete() {
    ConsoleHarness c = start("24h");
    String created = c.run("create " + URL + " 3");
    String shortUrl = ConsoleHarness.shortUrl(created);
    UUID owner = ConsoleHarness.userId(created);
    c.run("logout");
    c.run("create https://example.com");

    assertThat(c.run("edit " + shortUrl + " limit 100")).contains("Доступ запрещён");
    assertThat(c.run("edit " + shortUrl + " url https://evil.example")).contains("Доступ запрещён");
    assertThat(c.run("delete " + shortUrl)).contains("Доступ запрещён");
    assertThat(c.run("info " + shortUrl)).contains("Доступ запрещён");

    c.run("login " + owner);
    assertThat(c.run("info " + shortUrl)).contains("0 из 3").contains(URL);
    assertThat(c.run("edit " + shortUrl + " limit 100")).contains("0 из 100");
    assertThat(c.run("delete " + shortUrl)).contains("удалена");
    assertThat(c.run(shortUrl)).contains("не найдена");
  }

  @Test
  @DisplayName("владелец увеличивает лимит и снова открывает заблокированную ссылку")
  void ownerRaisesLimitToReactivate() {
    ConsoleHarness c = start("24h");
    String shortUrl = ConsoleHarness.shortUrl(c.run("create " + URL + " 1"));
    c.run(shortUrl);

    assertThat(c.run(shortUrl)).contains("Увеличьте лимит: edit " + shortUrl);
    assertThat(c.run("edit " + shortUrl + " limit 1")).contains("больше уже совершённых");
    assertThat(c.run("edit " + shortUrl + " limit 2")).contains("1 из 2").contains("активна");
    assertThat(c.run(shortUrl)).contains("переход 2 из 2");
  }

  @Test
  @DisplayName("данные сохраняются между перезапусками")
  void dataSurvivesRestart() {
    ConsoleHarness c = start("24h");
    String created = c.run("create " + URL + " 5");
    String shortUrl = ConsoleHarness.shortUrl(created);
    UUID owner = ConsoleHarness.userId(created);
    c.run(shortUrl);
    c.close();

    ConsoleHarness restarted = start("24h");
    assertThat(restarted.run("login " + owner)).contains("активных ссылок: 1");
    assertThat(restarted.run("info " + shortUrl)).contains("1 из 5");
  }

  @Test
  @DisplayName("ошибочный ввод не роняет программу и даёт подсказку")
  void invalidInputIsHandledGracefully() {
    ConsoleHarness c = start("24h");

    assertThat(c.run("crate " + URL)).contains("Неизвестная команда 'crate'").contains("'create'");
    assertThat(c.run("create")).contains("Ошибка").contains("Использование: create");
    assertThat(c.run("create ftp://example.com")).contains("не поддерживается");
    assertThat(c.run("create not_a_domain")).contains("корректный домен");
    assertThat(c.run("create " + URL + " много")).contains("целым числом");
    assertThat(c.run("create " + URL + " 0")).contains("от 1 до 1000");
    assertThat(c.run("create clck.ru/AbC12xY")).contains("самого сервиса");
    assertThat(c.run("whoami")).contains("UUID ещё не выдан");
    assertThat(c.run("list")).contains("create <адрес>");
    assertThat(c.run("login not-a-uuid")).contains("не является корректным UUID");
    assertThat(c.run("login " + UUID.randomUUID())).contains("не найден");
    assertThat(c.run("open")).contains("Укажите одну короткую ссылку");
    assertThat(c.run("open http://other.site/x")).contains("не похоже на короткую ссылку");
    assertThat(c.run("open clck.ru/NoSuch1")).contains("не найдена");
    assertThat(c.run("create \"" + URL)).contains("кавычка");

    String created = c.run("create " + URL);
    String shortUrl = ConsoleHarness.shortUrl(created);
    assertThat(c.run("edit " + shortUrl + " ttl 5")).contains("можно изменить limit или url");
    assertThat(c.run("edit " + shortUrl)).contains("Использование: edit");
    assertThat(c.run("list extra")).contains("не принимает аргументов");
    assertThat(c.run("help nothing")).contains("Нет такой команды");
    assertThat(c.run("   ")).isEmpty();
  }

  @Test
  @DisplayName("если браузер недоступен, адрес выводится для ручного открытия")
  void fallsBackToPrintingUrlWhenBrowserUnavailable() {
    ConsoleHarness c = start("24h");
    String shortUrl = ConsoleHarness.shortUrl(c.run("create " + URL));
    c.browser.setAvailable(false);

    assertThat(c.run(shortUrl)).contains("Откройте адрес вручную: " + URL);
  }

  @Test
  @DisplayName("полный интерактивный сеанс: справка, создание, переход, выход")
  void fullInteractiveSession() {
    ConsoleHarness c =
        start(
            "24h",
            String.join(
                "\n",
                "help",
                "help create",
                "config",
                "create " + URL + " 1",
                "list",
                "notifications",
                "exit",
                "this line is never read"));

    c.app.run();
    String output = c.output();

    assertThat(output).contains("=== Сервис коротких ссылок ===");
    assertThat(output).contains("Доступные команды:").contains("Быстрый старт:");
    assertThat(output).contains("Примеры:").contains("Синонимы: shorten, new");
    assertThat(output).contains("shortener.link.ttl").contains("1 д");
    assertThat(output).contains("Короткая ссылка создана: clck.ru/");
    assertThat(output).contains("Ваши ссылки (1)");
    assertThat(output).contains("Уведомлений пока нет");
    assertThat(output).contains("До встречи!");
    assertThat(output).doesNotContain("this line is never read");
  }

  @Test
  @DisplayName("конец ввода (Ctrl+D) корректно завершает программу")
  void endOfInputExitsGracefully() {
    ConsoleHarness c = start("24h", "whoami\n");

    c.app.run();

    assertThat(c.output()).contains("UUID ещё не выдан").contains("До встречи!");
  }
}
