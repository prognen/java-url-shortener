package ru.urlshortener.infrastructure.logging;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class LoggingConfigurer {

  private LoggingConfigurer() {}

  public static boolean configure(Path logFile) {
    LogManager.getLogManager().reset();
    Logger root = Logger.getLogger("");
    if (logFile == null) {
      root.setLevel(Level.OFF);
      return false;
    }
    try {
      Path parent = logFile.toAbsolutePath().getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
      Handler handler = new FileHandler(logFile.toString(), true);
      handler.setEncoding(StandardCharsets.UTF_8.name());
      handler.setFormatter(new LineFormatter());
      root.addHandler(handler);
      root.setLevel(Level.INFO);
      return true;
    } catch (IOException | SecurityException e) {
      root.setLevel(Level.OFF);
      return false;
    }
  }

  static final class LineFormatter extends Formatter {

    @Override
    public String format(LogRecord logRecord) {
      ZonedDateTime time = logRecord.getInstant().atZone(ZoneId.systemDefault());
      StringBuilder line =
          new StringBuilder()
              .append(String.format("%1$tF %1$tT", time))
              .append(' ')
              .append(String.format("%-7s", logRecord.getLevel().getName()))
              .append(" [")
              .append(logRecord.getLoggerName())
              .append("] ")
              .append(formatMessage(logRecord))
              .append(System.lineSeparator());
      if (logRecord.getThrown() != null) {
        StringWriter trace = new StringWriter();
        logRecord.getThrown().printStackTrace(new PrintWriter(trace));
        line.append(trace);
      }
      return line.toString();
    }
  }
}
