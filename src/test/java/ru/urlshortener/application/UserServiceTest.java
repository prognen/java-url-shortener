package ru.urlshortener.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ru.urlshortener.domain.User;
import ru.urlshortener.domain.exception.UserNotFoundException;
import ru.urlshortener.infrastructure.persistence.InMemoryUserRepository;
import ru.urlshortener.support.MutableClock;

class UserServiceTest {

  private final MutableClock clock = MutableClock.startingAt("2026-11-29T10:00:00Z");
  private final InMemoryUserRepository repository = new InMemoryUserRepository();
  private final UserService users = new UserService(repository, clock);

  @Test
  void registersUsersWithUniqueUuid() {
    User first = users.register();
    User second = users.register();

    assertThat(first.id()).isNotEqualTo(second.id());
    assertThat(first.createdAt()).isEqualTo(clock.instant());
    assertThat(repository.findAll()).containsExactlyInAnyOrder(first, second);
  }

  @Test
  void regeneratesUuidOnCollision() {
    UUID duplicate = UUID.randomUUID();
    UUID fresh = UUID.randomUUID();
    Iterator<UUID> ids = List.of(duplicate, duplicate, fresh).iterator();
    UserService service = new UserService(repository, clock, ids::next);

    assertThat(service.register().id()).isEqualTo(duplicate);
    assertThat(service.register().id()).isEqualTo(fresh);
  }

  @Test
  void findsRegisteredUserAndRejectsUnknown() {
    User user = users.register();
    UUID unknown = UUID.randomUUID();

    assertThat(users.getById(user.id())).isEqualTo(user);
    assertThat(users.exists(user.id())).isTrue();
    assertThat(users.exists(unknown)).isFalse();
    assertThat(users.exists(null)).isFalse();
    assertThatThrownBy(() -> users.getById(unknown))
        .isInstanceOf(UserNotFoundException.class)
        .hasMessageContaining(unknown.toString());
  }
}
