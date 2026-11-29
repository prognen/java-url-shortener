package ru.urlshortener.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.urlshortener.domain.Notification;
import ru.urlshortener.domain.NotificationType;
import ru.urlshortener.domain.ShortLink;
import ru.urlshortener.domain.User;

class DataStoreTest {

  private static final Instant NOW = Instant.parse("2026-11-29T10:00:00Z");

  @TempDir Path dir;

  private Path file() {
    return dir.resolve("nested/data.json");
  }

  @Test
  void changesArePersistedImmediatelyAndRestoredOnRestart() {
    DataStore store = DataStore.fileBacked(new JsonFileStorage(file()));
    User user = new User(UUID.randomUUID(), NOW);
    ShortLink link =
        new ShortLink("AbC12xY", "https://example.com", user.id(), NOW, NOW.plusSeconds(60), 5, 2);
    Notification notification =
        Notification.about(UUID.randomUUID(), NotificationType.LIMIT_REACHED, link, NOW);

    store.users().save(user);
    store.links().save(link);
    store.notifications().save(notification);

    assertThat(file()).exists();
    DataStore restored = DataStore.fileBacked(new JsonFileStorage(file()));
    assertThat(restored.users().findById(user.id())).contains(user);
    assertThat(restored.links().findByCode("AbC12xY")).contains(link);
    assertThat(restored.notifications().findByUser(user.id())).containsExactly(notification);
  }

  @Test
  void deletionIsPersisted() {
    DataStore store = DataStore.fileBacked(new JsonFileStorage(file()));
    UUID owner = UUID.randomUUID();
    store
        .links()
        .save(
            new ShortLink("Gone123", "https://example.com", owner, NOW, NOW.plusSeconds(60), 1, 0));

    assertThat(store.links().deleteByCode("Gone123")).isTrue();
    assertThat(store.links().deleteByCode("Gone123")).isFalse();

    DataStore restored = DataStore.fileBacked(new JsonFileStorage(file()));
    assertThat(restored.links().findAll()).isEmpty();
  }

  @Test
  void missingOrEmptyFileMeansEmptyStore() throws IOException {
    assertThat(new JsonFileStorage(file()).load()).isEqualTo(StorageSnapshot.empty());

    Files.createDirectories(file().getParent());
    Files.writeString(file(), "");
    assertThat(new JsonFileStorage(file()).load().links()).isEmpty();
  }

  @Test
  void corruptedFileIsReportedWithPath() throws IOException {
    Files.createDirectories(file().getParent());
    Files.writeString(file(), "{ not json");

    assertThatThrownBy(() -> DataStore.fileBacked(new JsonFileStorage(file())))
        .isInstanceOf(StorageException.class)
        .hasMessageContaining("повреждён")
        .hasMessageContaining("data.json");
  }

  @Test
  void invalidRecordIsReportedAsCorruption() throws IOException {
    Files.createDirectories(file().getParent());
    Files.writeString(file(), "{\"version\":1,\"links\":[{\"code\":\"x\",\"maxClicks\":0}]}");

    assertThatThrownBy(() -> new JsonFileStorage(file()).load())
        .isInstanceOf(StorageException.class);
  }

  @Test
  void inMemoryStoreDoesNotTouchDisk() {
    DataStore store = DataStore.inMemory();
    store.users().save(new User(UUID.randomUUID(), NOW));

    store.persist();

    assertThat(store.storage()).isEmpty();
    assertThat(store.snapshot().users()).hasSize(1);
  }
}
