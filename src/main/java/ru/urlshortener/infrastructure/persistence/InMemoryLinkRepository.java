package ru.urlshortener.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import ru.urlshortener.application.port.LinkRepository;
import ru.urlshortener.domain.ShortLink;

public final class InMemoryLinkRepository implements LinkRepository {

  private final Map<String, ShortLink> links = new ConcurrentHashMap<>();
  private final Runnable onChange;

  public InMemoryLinkRepository() {
    this(List.of(), () -> {});
  }

  public InMemoryLinkRepository(Collection<ShortLink> initial, Runnable onChange) {
    this.onChange = Objects.requireNonNull(onChange, "onChange");
    initial.forEach(link -> links.put(link.code(), link));
  }

  @Override
  public void save(ShortLink link) {
    links.put(link.code(), link);
    onChange.run();
  }

  @Override
  public Optional<ShortLink> findByCode(String code) {
    return Optional.ofNullable(links.get(code));
  }

  @Override
  public List<ShortLink> findByOwner(UUID ownerId) {
    return links.values().stream().filter(link -> link.isOwnedBy(ownerId)).toList();
  }

  @Override
  public List<ShortLink> findAll() {
    return List.copyOf(links.values());
  }

  @Override
  public boolean existsByCode(String code) {
    return links.containsKey(code);
  }

  @Override
  public boolean deleteByCode(String code) {
    boolean removed = links.remove(code) != null;
    if (removed) {
      onChange.run();
    }
    return removed;
  }
}
