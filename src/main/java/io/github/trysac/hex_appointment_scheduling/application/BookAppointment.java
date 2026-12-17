package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.CustomerName;
import io.github.trysac.hex_appointment_scheduling.domain.OverlappingAppointmentException;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;

/**
 * Inbound port: book an appointment in a free slot.
 *
 * <p>When the calendar is down the use case returns {@link BookingResult.Degraded}.
 */
public interface BookAppointment {

  /**
   * Books the requested slot.
   *
   * @param command the booking request
   * @return the booking outcome
   * @throws NullPointerException when {@code command} is null
   * @throws OverlappingAppointmentException when the slot conflicts with an existing appointment
   */
  BookingResult book(BookCommand command);

  /**
   * The booking request.
   *
   * @param slot the requested slot
   * @param customer the customer to book for
   */
  record BookCommand(TimeSlot slot, CustomerName customer) {}
}
