package ru.urlshortener.cli;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import ru.urlshortener.application.LinkPolicy;
import ru.urlshortener.cli.command.ConfigCommand;
import ru.urlshortener.cli.command.CreateCommand;
import ru.urlshortener.cli.command.DeleteCommand;
import ru.urlshortener.cli.command.EditCommand;
import ru.urlshortener.cli.command.ExitCommand;
import ru.urlshortener.cli.command.HelpCommand;
import ru.urlshortener.cli.command.InfoCommand;
import ru.urlshortener.cli.command.ListCommand;
import ru.urlshortener.cli.command.LoginCommand;
import ru.urlshortener.cli.command.LogoutCommand;
import ru.urlshortener.cli.command.NotificationsCommand;
import ru.urlshortener.cli.command.OpenCommand;
import ru.urlshortener.cli.command.WhoAmICommand;
import ru.urlshortener.domain.Notification;
import ru.urlshortener.domain.exception.ShortenerException;

public final class ConsoleApp {

  private static final Logger LOG = System.getLogger(ConsoleApp.class.getName());
  private static final String PROMPT = "> ";

  private final CliContext context;
  private final CommandRegistry registry;
  private final Command openCommand;

  public ConsoleApp(CliContext context) {
    this.context = Objects.requireNonNull(context, "context");
    LinkPolicy policy = context.links().policy();
    this.openCommand = new OpenCommand();
    CommandRegistry commands = new CommandRegistry();
    commands.registerAll(
        List.of(
            new CreateCommand(policy),
            openCommand,
            new ListCommand(),
            new InfoCommand(),
            new EditCommand(policy),
            new DeleteCommand(),
            new NotificationsCommand(),
            new WhoAmICommand(),
            new LoginCommand(),
            new LogoutCommand(),
            new ConfigCommand(),
            new HelpCommand(() -> commands),
            new ExitCommand()));
    this.registry = commands;
  }

  public CommandRegistry registry() {
    return registry;
  }

  public void run() {
    printBanner();
    while (!context.exitRequested()) {
      String line = context.terminal().readLine(PROMPT);
      if (line == null) {
        context.println("");
        break;
      }
      execute(line);
    }
    context.println("До встречи! Ваши ссылки сохранены.");
  }

  public void execute(String line) {
    String input = line.strip();
    if (!input.isEmpty()) {
      runSafely(input, () -> dispatch(input));
    }
    runSafely(input, this::deliverPendingNotifications);
  }

  private void runSafely(String input, Runnable action) {
    try {
      action.run();
    } catch (UsageException e) {
      context.println("Ошибка: " + e.getMessage());
      usageHint(input).ifPresent(context::println);
    } catch (CliException e) {
      context.println("Ошибка: " + e.getMessage());
    } catch (ShortenerException e) {
      context.println("Ошибка: " + context.formatter().error(e, currentUser()));
    } catch (RuntimeException e) {
      LOG.log(Level.ERROR, "Непредвиденная ошибка при выполнении '" + input + "'", e);
      context.println(
          "Непредвиденная ошибка: "
              + e.getMessage()
              + ". Команда не выполнена, программа продолжает работу.");
    }
  }

  private void dispatch(String input) {
    if (context.codec().isShortUrl(input)) {
      openCommand.execute(List.of(input), context);
      return;
    }
    ParsedCommand parsed = ParsedCommand.parse(input);
    Optional<Command> command = registry.find(parsed.name());
    if (command.isEmpty()) {
      String hint =
          registry
              .suggest(parsed.name())
              .map(name -> " Возможно, вы имели в виду '" + name + "'?")
              .orElse("");
      throw new CliException(
          "Неизвестная команда '" + parsed.name() + "'." + hint + " Список команд: help");
    }
    command.get().execute(parsed.args(), context);
  }

  private Optional<String> usageHint(String input) {
    List<String> tokens = ParsedCommand.tokenize(input);
    if (tokens.isEmpty()) {
      return Optional.empty();
    }
    return registry
        .find(tokens.getFirst())
        .map(command ->
            "Использование: " + command.usage() + "  (подробнее: help " + command.name() + ")");
  }

  private void deliverPendingNotifications() {
    context
        .session()
        .currentUser()
        .ifPresent(userId -> {
          List<Notification> unread = context.notifications().takeUnread(userId);
          unread.forEach(n -> context.println(context.formatter().notification(n)));
        });
  }

  private UUID currentUser() {
    return context.session().currentUser().orElse(null);
  }

  private void printBanner() {
    LinkPolicy policy = context.links().policy();
    context.println("=== Сервис коротких ссылок ===");
    context.println(
        "Ссылки живут "
            + MessageFormatter.duration(policy.ttl())
            + ", лимит переходов по умолчанию: "
            + policy.defaultMaxClicks()
            + ".");
    context.println(
        "Введите help для списка команд или сразу: create <адрес> [лимит]. Выход: exit");
  }
}
