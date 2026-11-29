package ru.urlshortener.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ru.urlshortener.domain.ShortLink;

public interface LinkRepository {

  void save(ShortLink link);

  Optional<ShortLink> findByCode(String code);

  List<ShortLink> findByOwner(UUID ownerId);

  List<ShortLink> findAll();

  boolean existsByCode(String code);

  boolean deleteByCode(String code);
}
