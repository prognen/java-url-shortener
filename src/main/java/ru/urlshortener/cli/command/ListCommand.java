package ru.urlshortener.cli.command;

import java.util.List;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;
import ru.urlshortener.cli.UsageException;
import ru.urlshortener.domain.ShortLink;

public final class ListCommand implements Command {

  @Override
  public String name() {
    return "list";
  }

  @Override
  public List<String> aliases() {
    return List.of("ls");
  }

  @Override
  public String usage() {
    return "list";
  }

  @Override
  public String summary() {
    return "показать мои ссылки";
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    if (!args.isEmpty()) {
      throw new UsageException("Команда list не принимает аргументов");
    }
    List<ShortLink> links = context.links().listOwned(context.requireUser());
    if (links.isEmpty()) {
      context.println("У вас нет активных ссылок. Создайте новую: create <адрес>");
      return;
    }
    context.println("Ваши ссылки (" + links.size() + "):");
    context.formatter().table(links).forEach(context::println);
  }
}
