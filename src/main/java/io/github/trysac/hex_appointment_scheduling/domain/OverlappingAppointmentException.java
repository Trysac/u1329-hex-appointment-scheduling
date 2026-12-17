package io.github.trysac.hex_appointment_scheduling.domain;

import java.util.Objects;

/** Thrown when a requested slot conflicts with an existing appointment under the buffer policy. */
public final class OverlappingAppointmentException extends SchedulingException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the error.
   *
   * @param requested the slot that was rejected
   * @throws NullPointerException when {@code requested} is null
   */
  public OverlappingAppointmentException(TimeSlot requested) {
    super(
        "OVERLAPPING_APPOINTMENT",
        "the requested slot "
            + Objects.requireNonNull(requested, "requested")
            + " overlaps an existing appointment");
  }
}
