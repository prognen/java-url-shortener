package ru.urlshortener.cli;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class Session {

  private volatile UUID currentUser;

  public Optional<UUID> currentUser() {
    return Optional.ofNullable(currentUser);
  }

  public boolean isCurrent(UUID userId) {
    return userId != null && userId.equals(currentUser);
  }

  public void login(UUID userId) {
    currentUser = Objects.requireNonNull(userId, "userId");
  }

  public void logout() {
    currentUser = null;
  }
}
