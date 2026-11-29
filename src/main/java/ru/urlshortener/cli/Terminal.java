package ru.urlshortener.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.Objects;

public final class Terminal {

  private final BufferedReader in;
  private final PrintStream out;
  private boolean awaitingInput;
  private String prompt = "";

  public Terminal(BufferedReader in, PrintStream out) {
    this.in = Objects.requireNonNull(in, "in");
    this.out = Objects.requireNonNull(out, "out");
  }

  public String readLine(String newPrompt) {
    synchronized (this) {
      prompt = newPrompt;
      out.print(newPrompt);
      out.flush();
      awaitingInput = true;
    }
    try {
      return in.readLine();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } finally {
      synchronized (this) {
        awaitingInput = false;
      }
    }
  }

  public synchronized void println(String text) {
    out.println(text);
    out.flush();
  }

  public synchronized void println() {
    println("");
  }

  public synchronized boolean isAwaitingInput() {
    return awaitingInput;
  }

  public synchronized void printAsync(String text) {
    if (awaitingInput) {
      out.println();
    }
    out.println(text);
    if (awaitingInput) {
      out.print(prompt);
    }
    out.flush();
  }
}
