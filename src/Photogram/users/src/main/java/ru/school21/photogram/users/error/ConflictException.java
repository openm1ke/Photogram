package ru.school21.photogram.users.error;

/** Thrown when request violates domain constraints. */
public class ConflictException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public ConflictException(String message) {
    super(message);
  }
}
