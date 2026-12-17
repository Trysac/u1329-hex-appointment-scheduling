package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;

/**
 * Outbound port to the external calendar.
 *
 * <p>When the calendar is down, implementations throw {@link CalendarUnavailableException}.
 */
public interface CalendarPort {

  /**
   * Reserves the slot in the external calendar.
   *
   * @param id the appointment identity, for correlation
   * @param slot the slot to reserve
   * @return the acknowledgement of the external system
   * @throws NullPointerException when an argument is null
   * @throws CalendarUnavailableException when the calendar is unreachable or rejects the call
   */
  CalendarAck reserve(AppointmentId id, TimeSlot slot);

  /**
   * Acknowledgement of the external calendar.
   *
   * @param appointmentId the acknowledged appointment
   */
  record CalendarAck(AppointmentId appointmentId) {}
}
