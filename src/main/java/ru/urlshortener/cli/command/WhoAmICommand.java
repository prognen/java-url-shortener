package ru.urlshortener.cli.command;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;

public final class WhoAmICommand implements Command {

  @Override
  public String name() {
    return "whoami";
  }

  @Override
  public String usage() {
    return "whoami";
  }

  @Override
  public String summary() {
    return "показать мой UUID";
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    Optional<UUID> user = context.session().currentUser();
    if (user.isEmpty()) {
      context.println(
          "UUID ещё не выдан: он появится после первой команды create. Или войдите: login <uuid>");
      return;
    }
    int links = context.links().listOwned(user.get()).size();
    context.println("Ваш UUID: " + user.get() + " (активных ссылок: " + links + ")");
  }
}
