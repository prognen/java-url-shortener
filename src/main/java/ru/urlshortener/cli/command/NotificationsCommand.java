package ru.urlshortener.cli.command;

import java.util.List;
import ru.urlshortener.cli.CliContext;
import ru.urlshortener.cli.Command;
import ru.urlshortener.domain.Notification;

public final class NotificationsCommand implements Command {

  @Override
  public String name() {
    return "notifications";
  }

  @Override
  public List<String> aliases() {
    return List.of("inbox");
  }

  @Override
  public String usage() {
    return "notifications";
  }

  @Override
  public String summary() {
    return "история уведомлений о моих ссылках";
  }

  @Override
  public void execute(List<String> args, CliContext context) {
    List<Notification> history = context.notifications().history(context.requireUser());
    if (history.isEmpty()) {
      context.println("Уведомлений пока нет.");
      return;
    }
    context.println("Уведомления (" + history.size() + "):");
    history.forEach(notification -> context.println(context.formatter().historyLine(notification)));
  }
}
