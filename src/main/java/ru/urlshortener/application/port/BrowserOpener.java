package ru.urlshortener.application.port;

import java.net.URI;

@FunctionalInterface
public interface BrowserOpener {

  void open(URI uri) throws BrowserUnavailableException;
}
