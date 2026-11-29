package ru.urlshortener.cli.command;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.CliException;
import ru.urlshortener.cli.Command;
import ru.urlshortener.cli.CommandRegistry;

public final class HelpCommand implements Command {

  private final Supplier<CommandRegistry> registry;

  public HelpCommand(Supplier<CommandRegistry> registry) {
    this.registry = registry;
  }

  @Override
  public String name() {
    return "help";
  }

  @Override
  public List<String> aliases() {
    return List.of("?", "h");
  }

  @Override
  public String usage() {
    return "help [команда]";
  }

  @Override
  public String summary() {
    return "список команд или подробная справка по команде";
  }

  @Override
  public List<String> examples() {
    return List.of("help", "help create");
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    if (args.isEmpty()) {
      printOverview(context);
    } else {
      printCommand(args.getFirst(), context);
    }
  }

  private void printOverview(CliContext context) {
    List<Command> commands = registry.get().all();
    int width = commands.stream().mapToInt(c -> c.usage().length()).max().orElse(10) + 2;
    context.println("Доступные команды:");
    for (Command command : commands) {
      context.println(String.format("  %-" + width + "s %s", command.usage(), command.summary()));
    }
    String example = context.codec().toShortUrl("AbC12xY");
    context.println("");
    context.println("Быстрый старт:");
    context.println("  create https://www.baeldung.com/java-9-http-client 5");
    context.println("  " + example + "        <- просто вставьте короткую ссылку, чтобы перейти");
    context.println("  list");
    context.println("Подробнее о команде: help <команда>, например: help edit");
  }

  private void printCommand(String name, CliContext context) {
    CommandRegistry commands = registry.get();
    Optional<Command> found = commands.find(name);
    if (found.isEmpty()) {
      String hint = commands.suggest(name).map(s -> " Возможно, вы имели в виду: " + s).orElse("");
      throw new CliException("Нет такой команды: '" + name + "'." + hint);
    }
    Command command = found.get();
    context.println(command.usage());
    context.println("  " + capitalize(command.summary()) + ".");
    if (!command.aliases().isEmpty()) {
      context.println("  Синонимы: " + String.join(", ", command.aliases()));
    }
    command.details().forEach(line -> context.println("  " + line));
    if (!command.examples().isEmpty()) {
      context.println("Примеры:");
      command.examples().forEach(example -> context.println("  " + example));
    }
  }

  private static String capitalize(String text) {
    return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
  }
}
