package ru.urlshortener.cli.command;

import java.util.List;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;
import ru.urlshortener.cli.UsageException;
import ru.urlshortener.domain.ShortLink;

public final class InfoCommand implements Command {

  @Override
  public String name() {
    return "info";
  }

  @Override
  public String usage() {
    return "info <ссылка>";
  }

  @Override
  public String summary() {
    return "подробности о моей ссылке (без перехода)";
  }

  @Override
  public List<String> examples() {
    return List.of("info clck.ru/AbC12xY");
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    if (args.size() != 1) {
      throw new UsageException("Укажите одну короткую ссылку");
    }
    ShortLink link =
        context.links().getOwned(context.requireUser(), context.requireCode(args.getFirst()));
    context.formatter().details(link).forEach(context::println);
  }
}
