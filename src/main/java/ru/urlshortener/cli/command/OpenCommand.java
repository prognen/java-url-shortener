package ru.urlshortener.cli.command;

import java.net.URI;
import java.util.List;
import ru.urlshortener.application.port.BrowserUnavailableException;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;
import ru.urlshortener.cli.UsageException;
import ru.urlshortener.domain.ShortLink;

public final class OpenCommand implements Command {

  @Override
  public String name() {
    return "open";
  }

  @Override
  public List<String> aliases() {
    return List.of("go");
  }

  @Override
  public String usage() {
    return "open <ссылка>";
  }

  @Override
  public String summary() {
    return "перейти по короткой ссылке (откроется браузер)";
  }

  @Override
  public List<String> details() {
    return List.of(
        "Каждый переход уменьшает оставшийся лимит. Когда лимит исчерпан или истёк",
        "срок жизни, ссылка становится недоступной, а автор получает уведомление.",
        "Короткую ссылку можно просто вставить в консоль без команды open.");
  }

  @Override
  public List<String> examples() {
    return List.of("open clck.ru/AbC12xY", "clck.ru/AbC12xY", "open AbC12xY");
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    if (args.size() != 1) {
      throw new UsageException("Укажите одну короткую ссылку");
    }
    ShortLink link = context.links().follow(context.requireCode(args.getFirst()));
    context.println(
        "Переход по "
            + context.formatter().shortUrl(link.code())
            + " -> "
            + link.originalUrl()
            + " (переход "
            + context.formatter().clicks(link)
            + ")");
    try {
      context.browser().open(URI.create(link.originalUrl()));
      context.println("Адрес открыт в браузере.");
    } catch (BrowserUnavailableException | IllegalArgumentException e) {
      context.println(
          "Не удалось открыть браузер ("
              + e.getMessage()
              + "). Откройте адрес вручную: "
              + link.originalUrl());
    }
    if (link.isLimitReached()) {
      context.println("Это был последний доступный переход: ссылка заблокирована.");
    }
  }
}
