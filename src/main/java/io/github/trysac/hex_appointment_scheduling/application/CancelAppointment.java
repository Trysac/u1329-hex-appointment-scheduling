package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.LateCancellationException;

/**
 * Inbound port: cancel an existing appointment.
 *
 * <p>Cancelling less than 24 hours before the start is rejected.
 */
public interface CancelAppointment {

  /**
   * Cancels the appointment.
   *
   * @param command the cancellation request
   * @throws NullPointerException when {@code command} is null
   * @throws AppointmentNotFoundException when no appointment has the requested identity
   * @throws LateCancellationException when less than 24 hours remain before the start
   */
  void cancel(CancelCommand command);

  /**
   * The cancellation request.
   *
   * @param id the identity of the appointment to cancel
   */
  record CancelCommand(AppointmentId id) {}
}
