package ru.school21.photogram.comments.error;

import java.io.Serial;

/** Thrown when requested data does not exist. */
public class NotFoundException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public NotFoundException(String message) {
    super(message);
  }
}
