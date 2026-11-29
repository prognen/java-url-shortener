package ru.urlshortener.infrastructure.browser;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import ru.urlshortener.application.port.BrowserOpener;
import ru.urlshortener.application.port.BrowserUnavailableException;

public final class DesktopBrowserOpener implements BrowserOpener {

  @Override
  public void open(URI uri) throws BrowserUnavailableException {
    if (tryDesktop(uri)) {
      return;
    }
    Optional<List<String>> command = systemCommand(uri);
    if (command.isEmpty()) {
      throw new BrowserUnavailableException("в этой системе не найден способ открыть браузер");
    }
    try {
      new ProcessBuilder(command.get()).redirectErrorStream(true).start();
    } catch (IOException e) {
      throw new BrowserUnavailableException("не удалось запустить браузер: " + e.getMessage(), e);
    }
  }

  private static boolean tryDesktop(URI uri) {
    try {
      if (GraphicsEnvironment.isHeadless() || !Desktop.isDesktopSupported()) {
        return false;
      }
      Desktop desktop = Desktop.getDesktop();
      if (!desktop.isSupported(Desktop.Action.BROWSE)) {
        return false;
      }
      desktop.browse(uri);
      return true;
    } catch (IOException | RuntimeException e) {
      return false;
    }
  }

  private static Optional<List<String>> systemCommand(URI uri) {
    String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    String url = uri.toASCIIString();
    if (os.contains("win")) {
      return Optional.of(List.of("rundll32", "url.dll,FileProtocolHandler", url));
    }
    if (os.contains("mac")) {
      return Optional.of(List.of("open", url));
    }
    if (os.contains("nux") || os.contains("nix") || os.contains("bsd")) {
      return Optional.of(List.of("xdg-open", url));
    }
    return Optional.empty();
  }
}
