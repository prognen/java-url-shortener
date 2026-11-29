package ru.urlshortener.application.port;

@FunctionalInterface
public interface ShortCodeGenerator {

  String generate();
}
