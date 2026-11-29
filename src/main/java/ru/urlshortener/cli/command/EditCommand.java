package ru.urlshortener.cli.command;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import ru.urlshortener.application.LinkPolicy;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;
import ru.urlshortener.cli.UsageException;
import ru.urlshortener.domain.ShortLink;

public final class EditCommand implements Command {

  private final LinkPolicy policy;

  public EditCommand(LinkPolicy policy) {
    this.policy = policy;
  }

  @Override
  public String name() {
    return "edit";
  }

  @Override
  public String usage() {
    return "edit <ссылка> limit <N> | url <адрес>";
  }

  @Override
  public String summary() {
    return "изменить лимит переходов или исходный адрес своей ссылки";
  }

  @Override
  public List<String> details() {
    return List.of(
        "Доступно только автору ссылки.",
        "limit — новый лимит: от 1 до "
            + policy.maxClicksLimit()
            + " и больше уже совершённых переходов.",
        "  Увеличение лимита снова открывает заблокированную ссылку.",
        "url   — новый исходный адрес; короткая ссылка и счётчик не меняются.",
        "Время жизни ссылки задаётся системой и не редактируется.");
  }

  @Override
  public List<String> examples() {
    return List.of("edit clck.ru/AbC12xY limit 50", "edit clck.ru/AbC12xY url https://example.com");
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    if (args.size() != 3) {
      throw new UsageException("Укажите ссылку, параметр (limit или url) и новое значение");
    }
    UUID userId = context.requireUser();
    String code = context.requireCode(args.get(0));
    String parameter = args.get(1).toLowerCase(Locale.ROOT);
    String value = args.get(2);
    ShortLink updated =
        switch (parameter) {
          case "limit" ->
              context.links().updateMaxClicks(userId, code, CreateCommand.parseLimit(value));
          case "url" -> context.links().updateOriginalUrl(userId, code, value);
          default ->
              throw new UsageException(
                  "Неизвестный параметр '" + args.get(1) + "': можно изменить limit или url");
        };
    context.println("Ссылка " + context.formatter().shortUrl(updated.code()) + " обновлена:");
    context.formatter().details(updated).forEach(context::println);
  }
}
