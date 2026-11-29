package ru.urlshortener.cli.command;

import java.util.List;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;

public final class ConfigCommand implements Command {

  @Override
  public String name() {
    return "config";
  }

  @Override
  public String usage() {
    return "config";
  }

  @Override
  public String summary() {
    return "показать текущие настройки сервиса";
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    context.println("Текущие настройки:");
    context
        .settings()
        .forEach((name, value) -> context.println(String.format("  %-38s %s", name, value)));
  }
}
