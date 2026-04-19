package ru.school21.photogram.users.error;

/** Thrown when current user has no access to target resource. */
public class ForbiddenException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public ForbiddenException(String message) {
    super(message);
  }
}
