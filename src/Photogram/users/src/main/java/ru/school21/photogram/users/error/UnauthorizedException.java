package ru.school21.photogram.users.error;

/** Thrown when request has no valid authorization token. */
public class UnauthorizedException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public UnauthorizedException(String message) {
    super(message);
  }
}
