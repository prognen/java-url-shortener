package ru.urlshortener.infrastructure.scheduling;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import ru.urlshortener.application.LinkService;
import ru.urlshortener.domain.ShortLink;

public final class ExpirationScheduler implements AutoCloseable {

  private static final Logger LOG = System.getLogger(ExpirationScheduler.class.getName());

  private final LinkService linkService;
  private final Duration interval;
  private final ScheduledExecutorService executor;

  public ExpirationScheduler(LinkService linkService, Duration interval) {
    this.linkService = Objects.requireNonNull(linkService, "linkService");
    this.interval = Objects.requireNonNull(interval, "interval");
    if (interval.isZero() || interval.isNegative()) {
      throw new IllegalArgumentException("interval must be positive");
    }
    this.executor =
        Executors.newSingleThreadScheduledExecutor(runnable -> {
          Thread thread = new Thread(runnable, "link-expiration");
          thread.setDaemon(true);
          return thread;
        });
  }

  public void start() {
    long millis = interval.toMillis();
    executor.scheduleWithFixedDelay(this::runOnce, millis, millis, TimeUnit.MILLISECONDS);
    LOG.log(Level.INFO, "Фоновое удаление просроченных ссылок: каждые {0}", interval);
  }

  void runOnce() {
    try {
      List<ShortLink> removed = linkService.removeExpired();
      if (!removed.isEmpty()) {
        LOG.log(Level.INFO, "Удалено просроченных ссылок: {0}", removed.size());
      }
    } catch (RuntimeException e) {
      LOG.log(Level.ERROR, "Ошибка фоновой очистки ссылок", e);
    }
  }

  @Override
  public void close() {
    executor.shutdownNow();
    try {
      executor.awaitTermination(1, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
