package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.SchedulingException;
import java.util.Objects;

/**
 * Thrown by a {@link CalendarPort} when the external calendar cannot be reached.
 *
 * <p>The message names only the kind of failure, never request data.
 */
public final class CalendarUnavailableException extends SchedulingException {

  private static final long serialVersionUID = 1L;

  /** Creates the error for a calendar that is down. */
  public CalendarUnavailableException() {
    super("CALENDAR_UNAVAILABLE", "the external calendar is unavailable");
  }

  /**
   * Creates the error wrapping the underlying failure.
   *
   * @param cause the underlying failure
   * @throws NullPointerException when {@code cause} is null
   */
  public CalendarUnavailableException(Throwable cause) {
    super("CALENDAR_UNAVAILABLE", message(cause), cause);
  }

  private static String message(Throwable cause) {
    Objects.requireNonNull(cause, "cause");
    return "the external calendar is unavailable: " + cause.getClass().getSimpleName();
  }
}
