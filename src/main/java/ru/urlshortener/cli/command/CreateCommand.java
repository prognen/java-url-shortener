package ru.urlshortener.cli.command;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ru.urlshortener.application.LinkPolicy;
import ru.urlshortener.application.LinkRequest;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;
import ru.urlshortener.cli.MessageFormatter;
import ru.urlshortener.cli.UsageException;
import ru.urlshortener.domain.ShortLink;
import ru.urlshortener.domain.User;

public final class CreateCommand implements Command {

  private final LinkPolicy policy;

  public CreateCommand(LinkPolicy policy) {
    this.policy = policy;
  }

  @Override
  public String name() {
    return "create";
  }

  @Override
  public List<String> aliases() {
    return List.of("shorten", "new");
  }

  @Override
  public String usage() {
    return "create <адрес> [лимит]";
  }

  @Override
  public String summary() {
    return "сократить ссылку (лимит по умолчанию: " + policy.defaultMaxClicks() + ")";
  }

  @Override
  public List<String> details() {
    return List.of(
        "Создаёт уникальную короткую ссылку. Даже один и тот же адрес у разных",
        "пользователей (и при повторном сокращении) получает разные короткие ссылки.",
        "Лимит переходов: от 1 до " + policy.maxClicksLimit() + ".",
        "Время жизни задаётся системой: " + MessageFormatter.duration(policy.ttl()) + ".",
        "Если у вас ещё нет UUID, он будет создан автоматически.",
        "Если схема не указана, используется https://.");
  }

  @Override
  public List<String> examples() {
    return List.of(
        "create https://www.baeldung.com/java-9-http-client",
        "create https://ru.stackoverflow.com 3",
        "create example.com/page?id=42 100");
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    if (args.isEmpty() || args.size() > 2) {
      throw new UsageException("Укажите адрес и, при желании, лимит переходов");
    }
    Integer limit = args.size() == 2 ? parseLimit(args.get(1)) : null;
    LinkRequest request = context.links().prepare(args.getFirst(), limit);
    Optional<UUID> currentUser = context.session().currentUser();
    UUID ownerId;
    if (currentUser.isPresent()) {
      ownerId = currentUser.get();
    } else {
      User user = context.users().register();
      ownerId = user.id();
      context.session().login(ownerId);
      context.println("Вам присвоен UUID: " + ownerId);
      context.println(
          "Сохраните его — по нему можно вернуться к своим ссылкам командой login <uuid>.");
    }
    ShortLink link = context.links().create(ownerId, request);
    context.println("Короткая ссылка создана: " + context.formatter().shortUrl(link.code()));
    context.formatter().details(link).forEach(context::println);
  }

  static Integer parseLimit(String raw) {
    try {
      return Integer.valueOf(raw);
    } catch (NumberFormatException e) {
      throw new UsageException("Лимит переходов должен быть целым числом, получено: '" + raw + "'");
    }
  }
}
