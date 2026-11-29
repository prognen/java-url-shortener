package ru.urlshortener.infrastructure.persistence;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

public final class JsonFileStorage {

  private final Path file;
  private final ObjectMapper mapper;

  public JsonFileStorage(Path file) {
    this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
    this.mapper =
        new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(SerializationFeature.INDENT_OUTPUT);
  }

  public Path file() {
    return file;
  }

  public synchronized StorageSnapshot load() {
    if (Files.notExists(file)) {
      return StorageSnapshot.empty();
    }
    try {
      if (Files.size(file) == 0) {
        return StorageSnapshot.empty();
      }
      StorageSnapshot snapshot = mapper.readValue(file.toFile(), StorageSnapshot.class);
      snapshot.toUsers();
      snapshot.toLinks();
      snapshot.toNotifications();
      return snapshot;
    } catch (JacksonException | IllegalArgumentException | NullPointerException e) {
      throw new StorageException(
          "Файл данных " + file + " повреждён: " + e.getMessage() + ". Исправьте или удалите его",
          e);
    } catch (IOException e) {
      throw new StorageException("Не удалось прочитать файл данных " + file, e);
    }
  }

  public synchronized void save(StorageSnapshot snapshot) {
    try {
      Path parent = file.getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
      Path temp = file.resolveSibling(file.getFileName() + ".tmp");
      mapper.writeValue(temp.toFile(), snapshot);
      try {
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException e) {
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
      }
    } catch (IOException e) {
      throw new StorageException("Не удалось сохранить данные в файл " + file, e);
    }
  }
}
