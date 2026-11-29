package ru.urlshortener.cli.command;

import java.util.List;
import java.util.UUID;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;
import ru.urlshortener.cli.UsageException;

public final class LoginCommand implements Command {

  @Override
  public String name() {
    return "login";
  }

  @Override
  public List<String> aliases() {
    return List.of("switch");
  }

  @Override
  public String usage() {
    return "login <uuid>";
  }

  @Override
  public String summary() {
    return "переключиться на пользователя по UUID";
  }

  @Override
  public List<String> details() {
    return List.of(
        "Авторизации нет: пользователь определяется только по UUID, который выдаётся",
        "при создании первой ссылки. Так можно работать с несколькими пользователями.");
  }

  @Override
  public List<String> examples() {
    return List.of("login 3f2b8c1e-5d4a-4e8f-9c7b-1a2b3c4d5e6f");
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    if (args.size() != 1) {
      throw new UsageException("Укажите UUID пользователя");
    }
    UUID userId;
    try {
      userId = UUID.fromString(args.getFirst());
    } catch (IllegalArgumentException e) {
      throw new UsageException("'" + args.getFirst() + "' не является корректным UUID");
    }
    context.users().getById(userId);
    context.session().login(userId);
    int links = context.links().listOwned(userId).size();
    context.println("Вы вошли как " + userId + " (активных ссылок: " + links + ")");
  }
}
