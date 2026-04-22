package ru.school21.photogram.gateway.service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

/** In-memory retry + circuit breaker for gateway read operations. */
@Service
public class ReadResilienceService {
  private static final Logger LOGGER = LoggerFactory.getLogger(ReadResilienceService.class);
  private static final long NO_DELAY_MS = 0L;
  private final int retryMaxAttempts;
  private final long retryDelayMs;
  private final int breakerFailureThreshold;
  private final long breakerOpenTimeoutMs;
  private final Map<String, CircuitState> circuits = new ConcurrentHashMap<>();

  /** Creates service with resilience settings from config. */
  public ReadResilienceService(
      @Value("${gateway.resilience.retry.max-attempts:3}") int retryMaxAttempts,
      @Value("${gateway.resilience.retry.delay-ms:150}") long retryDelayMs,
      @Value("${gateway.resilience.circuit-breaker.failure-threshold:3}")
          int breakerFailureThreshold,
      @Value("${gateway.resilience.circuit-breaker.open-timeout-ms:5000}")
          long breakerOpenTimeoutMs) {
    this.retryMaxAttempts = Math.max(1, retryMaxAttempts);
    this.retryDelayMs = Math.max(0L, retryDelayMs);
    this.breakerFailureThreshold = Math.max(1, breakerFailureThreshold);
    this.breakerOpenTimeoutMs = Math.max(0L, breakerOpenTimeoutMs);
  }

  /** Executes read call with retry and in-memory circuit breaker. */
  public <T> T executeRead(
      String circuitKey, Runnable healthcheckOperation, Supplier<T> operation) {
    CircuitState state =
        circuits.computeIfAbsent(circuitKey, ignored -> new CircuitState(circuitKey));
    Instant now = Instant.now();
    synchronized (state) {
      if (state.mode == CircuitMode.OPEN && now.isBefore(state.openUntil)) {
        throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE, "Service temporarily unavailable");
      }
      if (state.mode == CircuitMode.OPEN && !now.isBefore(state.openUntil)) {
        if (!isServiceAlive(healthcheckOperation)) {
          reopenCircuit(state);
          throw new ResponseStatusException(
              HttpStatus.SERVICE_UNAVAILABLE, "Service temporarily unavailable");
        }
        setMode(state, CircuitMode.HALF_OPEN);
      }
    }

    RestClientException lastRetryable = null;
    for (int attempt = 1; attempt <= retryMaxAttempts; attempt++) {
      try {
        T result = operation.get();
        onSuccess(state);
        return result;
      } catch (RestClientException exception) {
        if (!isRetryable(exception)) {
          onSuccess(state);
          throw exception;
        }
        lastRetryable = exception;
        if (attempt < retryMaxAttempts) {
          sleepDelay();
        }
      }
    }

    onFailure(state);
    throw lastRetryable;
  }

  private void onSuccess(CircuitState state) {
    synchronized (state) {
      setMode(state, CircuitMode.CLOSED);
      state.consecutiveFailures = 0;
      state.openUntil = Instant.EPOCH;
    }
  }

  private void onFailure(CircuitState state) {
    synchronized (state) {
      if (state.mode == CircuitMode.HALF_OPEN) {
        reopenCircuit(state);
        return;
      }

      state.consecutiveFailures++;
      if (state.consecutiveFailures >= breakerFailureThreshold) {
        reopenCircuit(state);
      }
    }
  }

  private boolean isServiceAlive(Runnable healthcheckOperation) {
    for (int attempt = 1; attempt <= retryMaxAttempts; attempt++) {
      try {
        healthcheckOperation.run();
        return true;
      } catch (RestClientException exception) {
        if (!isRetryable(exception)) {
          return false;
        }
        if (attempt < retryMaxAttempts) {
          sleepDelay();
        }
      }
    }
    return false;
  }

  private boolean isRetryable(RestClientException exception) {
    if (exception instanceof ResourceAccessException) {
      return true;
    }
    if (exception instanceof RestClientResponseException responseException) {
      return responseException.getStatusCode().is5xxServerError();
    }
    return false;
  }

  private void sleepDelay() {
    if (retryDelayMs <= NO_DELAY_MS) {
      return;
    }
    try {
      Thread.sleep(retryDelayMs);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE, "Retry interrupted", exception);
    }
  }

  private void reopenCircuit(CircuitState state) {
    setMode(state, CircuitMode.OPEN);
    state.openUntil = Instant.now().plusMillis(breakerOpenTimeoutMs);
  }

  private static final class CircuitState {
    private final String key;
    private CircuitMode mode = CircuitMode.CLOSED;
    private int consecutiveFailures;
    private Instant openUntil = Instant.EPOCH;

    private CircuitState(String key) {
      this.key = key;
    }
  }

  private enum CircuitMode {
    CLOSED,
    OPEN,
    HALF_OPEN
  }

  private void setMode(CircuitState state, CircuitMode newMode) {
    CircuitMode oldMode = state.mode;
    state.mode = newMode;
    if (oldMode != newMode && LOGGER.isInfoEnabled()) {
      LOGGER.info(
          "Circuit breaker '{}' state changed: {} -> {}",
          state.key,
          oldMode.name(),
          newMode.name());
    }
  }
}
