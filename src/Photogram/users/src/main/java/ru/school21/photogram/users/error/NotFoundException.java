package ru.school21.photogram.users.error;

/** Thrown when requested resource does not exist. */
public class NotFoundException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Creates exception with message. */
  public NotFoundException(String message) {
    super(message);
  }
}
