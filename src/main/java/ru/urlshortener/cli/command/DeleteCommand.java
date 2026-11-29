package ru.urlshortener.cli.command;

import java.util.List;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;
import ru.urlshortener.cli.UsageException;
import ru.urlshortener.domain.ShortLink;

public final class DeleteCommand implements Command {

  @Override
  public String name() {
    return "delete";
  }

  @Override
  public List<String> aliases() {
    return List.of("rm");
  }

  @Override
  public String usage() {
    return "delete <ссылка>";
  }

  @Override
  public String summary() {
    return "удалить свою ссылку";
  }

  @Override
  public List<String> examples() {
    return List.of("delete clck.ru/AbC12xY");
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    if (args.size() != 1) {
      throw new UsageException("Укажите одну короткую ссылку");
    }
    ShortLink deleted =
        context.links().delete(context.requireUser(), context.requireCode(args.getFirst()));
    context.println(
        "Ссылка "
            + context.formatter().shortUrl(deleted.code())
            + " удалена (вела на "
            + deleted.originalUrl()
            + ")");
  }
}
