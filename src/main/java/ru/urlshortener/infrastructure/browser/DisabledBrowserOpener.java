package ru.urlshortener.infrastructure.browser;

import java.net.URI;
import ru.urlshortener.application.port.BrowserOpener;
import ru.urlshortener.application.port.BrowserUnavailableException;

public final class DisabledBrowserOpener implements BrowserOpener {

  @Override
  public void open(URI uri) throws BrowserUnavailableException {
    throw new BrowserUnavailableException(
        "открытие браузера отключено параметром shortener.browser.enabled");
  }
}
