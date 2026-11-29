package ru.urlshortener.cli;

import java.util.List;

public interface Command {

  String name();

  default List<String> aliases() {
    return List.of();
  }

  String usage();

  String summary();

  default List<String> details() {
    return List.of();
  }

  default List<String> examples() {
    return List.of();
  }

  void execute(List<String> args, CliContext context);
}
