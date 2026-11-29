package ru.urlshortener.support;

import java.net.URI;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import ru.urlshortener.application.port.BrowserOpener;
import ru.urlshortener.application.port.BrowserUnavailableException;

public final class RecordingBrowserOpener implements BrowserOpener {

  private final List<URI> opened = new CopyOnWriteArrayList<>();
  private volatile boolean available = true;

  @Override
  public void open(URI uri) throws BrowserUnavailableException {
    if (!available) {
      throw new BrowserUnavailableException("браузер недоступен в тесте");
    }
    opened.add(uri);
  }

  public void setAvailable(boolean available) {
    this.available = available;
  }

  public List<URI> opened() {
    return List.copyOf(opened);
  }
}
