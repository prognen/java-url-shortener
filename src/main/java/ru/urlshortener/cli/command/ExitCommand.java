package ru.urlshortener.cli.command;

import java.util.List;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;

public final class ExitCommand implements Command {

  @Override
  public String name() {
    return "exit";
  }

  @Override
  public List<String> aliases() {
    return List.of("quit", "q");
  }

  @Override
  public String usage() {
    return "exit";
  }

  @Override
  public String summary() {
    return "выйти из программы (данные сохраняются)";
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    context.requestExit();
  }
}
