package io.github.trysac.hex_appointment_scheduling.adapters.calendar;

import java.util.Objects;

/**
 * Failure of a raw call to the external calendar, before resilience is applied.
 *
 * <p>Messages never contain request data.
 */
public class ExternalCalendarException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message the kind of failure
   * @throws NullPointerException when {@code message} is null
   */
  public ExternalCalendarException(String message) {
    super(Objects.requireNonNull(message, "message"));
  }

  /** The call timed out. */
  static final class Timeout extends ExternalCalendarException {

    private static final long serialVersionUID = 1L;

    Timeout() {
      super("calendar call timed out");
    }
  }
}
