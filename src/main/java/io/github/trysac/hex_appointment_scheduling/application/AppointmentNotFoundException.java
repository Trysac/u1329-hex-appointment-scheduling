package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.SchedulingException;
import java.util.Objects;

/** Thrown when no appointment exists for the requested identity. */
public final class AppointmentNotFoundException extends SchedulingException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the error.
   *
   * @param id the identity that was not found
   * @throws NullPointerException when {@code id} is null
   */
  public AppointmentNotFoundException(AppointmentId id) {
    super("APPOINTMENT_NOT_FOUND", "no appointment with id " + Objects.requireNonNull(id, "id"));
  }
}
