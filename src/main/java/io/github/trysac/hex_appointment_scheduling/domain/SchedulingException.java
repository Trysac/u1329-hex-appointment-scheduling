package io.github.trysac.hex_appointment_scheduling.domain;

import java.util.Objects;

/**
 * Base error of this library with a stable machine-readable code.
 *
 * <p>Messages never contain secrets or more than 200 characters of input.
 */
public class SchedulingException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private final String code;

  /**
   * Creates a new error.
   *
   * @param code the stable machine-readable error code, 1..64 characters
   * @param message the human-readable description
   * @throws NullPointerException when {@code code} or {@code message} is null
   * @throws IllegalArgumentException when {@code code} is blank or longer than 64 characters
   */
  protected SchedulingException(String code, String message) {
    this(code, message, null);
  }

  /**
   * Creates a new error with a cause.
   *
   * @param code the stable machine-readable error code, 1..64 characters
   * @param message the human-readable description
   * @param cause the underlying failure, may be null
   * @throws NullPointerException when {@code code} or {@code message} is null
   * @throws IllegalArgumentException when {@code code} is blank or longer than 64 characters
   */
  protected SchedulingException(String code, String message, Throwable cause) {
    super(message, cause);
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(message, "message");
    if (code.isBlank() || code.length() > 64) {
      throw new IllegalArgumentException("code must be 1..64 characters");
    }
    this.code = code;
  }

  /**
   * Returns the stable machine-readable error code, for example {@code LATE_CANCELLATION}.
   *
   * @return the machine-readable error code
   */
  public String getCode() {
    return code;
  }
}
