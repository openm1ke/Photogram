package ru.school21.photogram.gateway.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

@SuppressWarnings("PMD")
class ReadResilienceServiceTest {
  @Test
  void executeReadShouldRetryAndSucceed() {
    ReadResilienceService service = new ReadResilienceService(3, 0, 2, 1000);
    AtomicInteger attempts = new AtomicInteger();

    String result =
        service.executeRead(
            "images-read",
            () -> {},
            () -> {
              int attempt = attempts.incrementAndGet();
              if (attempt < 3) {
                throw new ResourceAccessException("temporary");
              }
              return "ok";
            });

    assertEquals("ok", result);
    assertEquals(3, attempts.get());
  }

  @Test
  void executeReadShouldOpenCircuitAfterThresholdFailures() {
    ReadResilienceService service = new ReadResilienceService(1, 0, 2, 10000);

    assertThrows(
        ResourceAccessException.class,
        () ->
            service.executeRead(
                "users-read",
                () -> {},
                () -> {
                  throw new ResourceAccessException("down");
                }));
    assertThrows(
        ResourceAccessException.class,
        () ->
            service.executeRead(
                "users-read",
                () -> {},
                () -> {
                  throw new ResourceAccessException("down");
                }));

    AtomicInteger counter = new AtomicInteger();
    assertThrows(
        ResponseStatusException.class,
        () ->
            service.executeRead(
                "users-read",
                () -> {},
                () -> {
                  counter.incrementAndGet();
                  return "never";
                }));
    assertEquals(0, counter.get());
  }

  @Test
  void executeReadShouldCloseCircuitAfterOpenTimeoutAndSuccessfulProbe() throws Exception {
    ReadResilienceService service = new ReadResilienceService(1, 0, 1, 30);

    assertThrows(
        ResourceAccessException.class,
        () ->
            service.executeRead(
                "comments-read",
                () -> {},
                () -> {
                  throw new ResourceAccessException("down");
                }));
    assertThrows(
        ResponseStatusException.class,
        () -> service.executeRead("comments-read", () -> {}, () -> "blocked"));

    Thread.sleep(40L);
    assertEquals("ok", service.executeRead("comments-read", () -> {}, () -> "ok"));
  }
}
