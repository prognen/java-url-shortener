package ru.urlshortener.cli.command;

import java.util.List;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;

public final class LogoutCommand implements Command {

  @Override
  public String name() {
    return "logout";
  }

  @Override
  public String usage() {
    return "logout";
  }

  @Override
  public String summary() {
    return "выйти из текущего пользователя (следующий create выдаст новый UUID)";
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    if (context.session().currentUser().isEmpty()) {
      context.println("Вы и так не вошли ни под одним UUID.");
      return;
    }
    context.session().logout();
    context.println("Вы вышли. Следующая команда create создаст нового пользователя.");
  }
}
