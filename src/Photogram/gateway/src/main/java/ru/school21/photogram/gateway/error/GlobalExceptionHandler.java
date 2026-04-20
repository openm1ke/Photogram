package ru.school21.photogram.gateway.error;

import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Maps gateway and downstream exceptions to a unified API error payload.
 *
 * <p>For {@link RestClientResponseException} gateway keeps downstream HTTP status (fallback 502 for
 * unknown status code values).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
  /** Handles bean validation errors. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiErrorResponse> handleValidation(
      MethodArgumentNotValidException exception) {
    FieldError firstError =
        exception.getBindingResult().getFieldErrors().stream().findFirst().orElse(null);
    String message = firstError == null ? "Validation failed" : firstError.getDefaultMessage();
    return error(HttpStatus.BAD_REQUEST, message);
  }

  /** Handles parameter constraint violations. */
  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
      ConstraintViolationException exception) {
    return error(HttpStatus.BAD_REQUEST, exception.getMessage());
  }

  /** Handles explicit status-based errors. */
  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<ApiErrorResponse> handleStatus(ResponseStatusException exception) {
    HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
    String message =
        exception.getReason() == null ? status.getReasonPhrase() : exception.getReason();
    return error(status, message);
  }

  /** Handles downstream HTTP errors. */
  @ExceptionHandler(RestClientResponseException.class)
  public ResponseEntity<ApiErrorResponse> handleRestClientResponse(
      RestClientResponseException exception) {
    HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
    HttpStatus effectiveStatus = status == null ? HttpStatus.BAD_GATEWAY : status;
    String message = exception.getResponseBodyAsString();
    if (message == null || message.isBlank()) {
      message = effectiveStatus.getReasonPhrase();
    }
    return error(effectiveStatus, message);
  }

  /** Handles downstream connection errors. */
  @ExceptionHandler(ResourceAccessException.class)
  public ResponseEntity<ApiErrorResponse> handleResourceAccess(ResourceAccessException exception) {
    return error(HttpStatus.SERVICE_UNAVAILABLE, "Downstream service unavailable");
  }

  /** Handles all unexpected errors. */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiErrorResponse> handleGeneric(Exception exception) {
    return error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
  }

  private ResponseEntity<ApiErrorResponse> error(HttpStatus status, String message) {
    ApiErrorResponse body =
        new ApiErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(), message);
    return ResponseEntity.status(status).body(body);
  }
}
