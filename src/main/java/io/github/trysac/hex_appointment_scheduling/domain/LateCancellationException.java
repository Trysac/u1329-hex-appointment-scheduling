package io.github.trysac.hex_appointment_scheduling.domain;

import java.time.Duration;
import java.util.Objects;

/** Thrown when an appointment is cancelled less than 24 hours before its start. */
public final class LateCancellationException extends SchedulingException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the error.
   *
   * @param remaining the lead time left when cancelling; negative when it already started
   * @throws NullPointerException when {@code remaining} is null
   */
  public LateCancellationException(Duration remaining) {
    super(
        "LATE_CANCELLATION",
        "an appointment can only be cancelled at least 24 hours before it starts (remaining"
            + " lead time: "
            + Objects.requireNonNull(remaining, "remaining")
            + ")");
  }
}
