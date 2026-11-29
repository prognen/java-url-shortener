package ru.urlshortener.cli;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class CommandRegistry {

  private static final int MAX_SUGGESTION_DISTANCE = 2;

  private final Map<String, Command> byName = new LinkedHashMap<>();
  private final List<Command> commands = new ArrayList<>();

  public CommandRegistry register(Command command) {
    commands.add(command);
    put(command.name(), command);
    command.aliases().forEach(alias -> put(alias, command));
    return this;
  }

  public CommandRegistry registerAll(Collection<? extends Command> toRegister) {
    toRegister.forEach(this::register);
    return this;
  }

  private void put(String key, Command command) {
    String normalized = key.toLowerCase(Locale.ROOT);
    if (byName.putIfAbsent(normalized, command) != null) {
      throw new IllegalArgumentException("Команда уже зарегистрирована: " + key);
    }
  }

  public Optional<Command> find(String name) {
    return Optional.ofNullable(byName.get(name.toLowerCase(Locale.ROOT)));
  }

  public List<Command> all() {
    return Collections.unmodifiableList(commands);
  }

  public Optional<String> suggest(String input) {
    String normalized = input.toLowerCase(Locale.ROOT);
    String best = null;
    int bestDistance = Integer.MAX_VALUE;
    for (String candidate : byName.keySet()) {
      int distance = distance(normalized, candidate);
      if (distance < bestDistance) {
        bestDistance = distance;
        best = candidate;
      }
    }
    if (best == null || bestDistance > MAX_SUGGESTION_DISTANCE) {
      return Optional.empty();
    }
    return Optional.of(byName.get(best).name());
  }

  static int distance(String a, String b) {
    int[] previous = new int[b.length() + 1];
    int[] current = new int[b.length() + 1];
    for (int j = 0; j <= b.length(); j++) {
      previous[j] = j;
    }
    for (int i = 1; i <= a.length(); i++) {
      current[0] = i;
      for (int j = 1; j <= b.length(); j++) {
        int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
        current[j] =
            Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
      }
      int[] swap = previous;
      previous = current;
      current = swap;
    }
    return previous[b.length()];
  }
}
