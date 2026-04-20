package ru.school21.photogram.images.error;

import java.io.Serial;

/** Thrown when user has insufficient privileges. */
public class ForbiddenException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public ForbiddenException(String message) {
    super(message);
  }
}
