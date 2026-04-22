package ru.school21.photogram.comments.error;

import java.io.Serial;

/** Thrown when request conflicts with current state. */
public class ConflictException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public ConflictException(String message) {
    super(message);
  }
}
