package ru.urlshortener.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ru.urlshortener.domain.User;

public interface UserRepository {

  void save(User user);

  Optional<User> findById(UUID id);

  List<User> findAll();
}
