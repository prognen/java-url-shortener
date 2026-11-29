package ru.urlshortener.infrastructure.persistence;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.List;
import java.util.Optional;
import ru.urlshortener.application.port.LinkRepository;
import ru.urlshortener.application.port.NotificationRepository;
import ru.urlshortener.application.port.UserRepository;

public final class DataStore {

  private static final Logger LOG = System.getLogger(DataStore.class.getName());

  private final JsonFileStorage storage;
  private final InMemoryUserRepository users;
  private final InMemoryLinkRepository links;
  private final InMemoryNotificationRepository notifications;

  private DataStore(JsonFileStorage storage, StorageSnapshot snapshot) {
    this.storage = storage;
    Runnable onChange = this::persist;
    this.users = new InMemoryUserRepository(snapshot.toUsers(), onChange);
    this.links = new InMemoryLinkRepository(snapshot.toLinks(), onChange);
    this.notifications = new InMemoryNotificationRepository(snapshot.toNotifications(), onChange);
  }

  public static DataStore inMemory() {
    return new DataStore(null, StorageSnapshot.empty());
  }

  public static DataStore fileBacked(JsonFileStorage storage) {
    StorageSnapshot snapshot = storage.load();
    LOG.log(
        Level.INFO,
        "Загружено из {0}: пользователей {1}, ссылок {2}",
        storage.file(),
        snapshot.users().size(),
        snapshot.links().size());
    return new DataStore(storage, snapshot);
  }

  public UserRepository users() {
    return users;
  }

  public LinkRepository links() {
    return links;
  }

  public NotificationRepository notifications() {
    return notifications;
  }

  public Optional<JsonFileStorage> storage() {
    return Optional.ofNullable(storage);
  }

  public synchronized void persist() {
    if (storage == null) {
      return;
    }
    storage.save(snapshot());
  }

  public StorageSnapshot snapshot() {
    return StorageSnapshot.of(
        List.copyOf(users.findAll()),
        List.copyOf(links.findAll()),
        List.copyOf(notifications.findAll()));
  }
}
