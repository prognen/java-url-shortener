package ru.urlshortener.application;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import ru.urlshortener.application.port.UserRepository;
import ru.urlshortener.domain.User;
import ru.urlshortener.domain.exception.UserNotFoundException;

public final class UserService {

  private final UserRepository users;
  private final Clock clock;
  private final Supplier<UUID> idGenerator;

  public UserService(UserRepository users, Clock clock) {
    this(users, clock, UUID::randomUUID);
  }

  public UserService(UserRepository users, Clock clock, Supplier<UUID> idGenerator) {
    this.users = Objects.requireNonNull(users, "users");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
  }

  public synchronized User register() {
    UUID id = idGenerator.get();
    while (users.findById(id).isPresent()) {
      id = idGenerator.get();
    }
    User user = new User(id, clock.instant());
    users.save(user);
    return user;
  }

  public User getById(UUID id) {
    Objects.requireNonNull(id, "id");
    return users.findById(id).orElseThrow(() -> new UserNotFoundException(id));
  }

  public boolean exists(UUID id) {
    return id != null && users.findById(id).isPresent();
  }
}
