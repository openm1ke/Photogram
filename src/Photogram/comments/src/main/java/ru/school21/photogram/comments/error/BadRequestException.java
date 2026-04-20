package ru.school21.photogram.comments.error;

import java.io.Serial;

/** Thrown when request data is invalid. */
public class BadRequestException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public BadRequestException(String message) {
    super(message);
  }
}
