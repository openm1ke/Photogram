package ru.school21.photogram.comments.error;

import java.io.Serial;

/** Thrown when request is unauthenticated. */
public class UnauthorizedException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public UnauthorizedException(String message) {
    super(message);
  }
}
