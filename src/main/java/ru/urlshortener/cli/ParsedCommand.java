package ru.urlshortener.cli;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public record ParsedCommand(String name, List<String> args) {

  public ParsedCommand {
    Objects.requireNonNull(name, "name");
    args = List.copyOf(args);
  }

  public static ParsedCommand parse(String line) {
    List<String> tokens = tokenize(line);
    if (tokens.isEmpty()) {
      return new ParsedCommand("", List.of());
    }
    return new ParsedCommand(
        tokens.getFirst().toLowerCase(Locale.ROOT), tokens.subList(1, tokens.size()));
  }

  static List<String> tokenize(String line) {
    List<String> tokens = new ArrayList<>();
    StringBuilder current = new StringBuilder();
    boolean inQuotes = false;
    boolean hasToken = false;
    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (c == '"') {
        inQuotes = !inQuotes;
        hasToken = true;
      } else if (Character.isWhitespace(c) && !inQuotes) {
        if (hasToken) {
          tokens.add(current.toString());
          current.setLength(0);
          hasToken = false;
        }
      } else {
        current.append(c);
        hasToken = true;
      }
    }
    if (inQuotes) {
      throw new CliException("Не закрыта кавычка в команде");
    }
    if (hasToken) {
      tokens.add(current.toString());
    }
    return tokens;
  }
}
