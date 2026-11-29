package ru.urlshortener.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import ru.urlshortener.application.port.UserRepository;
import ru.urlshortener.domain.User;

public final class InMemoryUserRepository implements UserRepository {

  private final Map<UUID, User> users = new ConcurrentHashMap<>();
  private final Runnable onChange;

  public InMemoryUserRepository() {
    this(List.of(), () -> {});
  }

  public InMemoryUserRepository(Collection<User> initial, Runnable onChange) {
    this.onChange = Objects.requireNonNull(onChange, "onChange");
    initial.forEach(user -> users.put(user.id(), user));
  }

  @Override
  public void save(User user) {
    users.put(user.id(), user);
    onChange.run();
  }

  @Override
  public Optional<User> findById(UUID id) {
    return Optional.ofNullable(users.get(id));
  }

  @Override
  public List<User> findAll() {
    return List.copyOf(users.values());
  }
}
