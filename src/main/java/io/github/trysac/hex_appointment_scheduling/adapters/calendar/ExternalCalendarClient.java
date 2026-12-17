package io.github.trysac.hex_appointment_scheduling.adapters.calendar;

import io.github.trysac.hex_appointment_scheduling.application.CalendarPort;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;

/**
 * Raw boundary to the external calendar system, before any resilience is applied.
 *
 * <p>Failures and timeouts are reported as {@link ExternalCalendarException}.
 */
public interface ExternalCalendarClient {

  /**
   * Reserves the slot in the external system.
   *
   * @param id the appointment identity, for correlation
   * @param slot the slot to reserve
   * @return the acknowledgement
   * @throws ExternalCalendarException when the call fails or times out
   */
  CalendarPort.CalendarAck reserve(AppointmentId id, TimeSlot slot);
}
