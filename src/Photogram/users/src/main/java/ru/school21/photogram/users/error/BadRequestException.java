package ru.school21.photogram.users.error;

/** Thrown when request data is invalid. */
public class BadRequestException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public BadRequestException(String message) {
    super(message);
  }
}
