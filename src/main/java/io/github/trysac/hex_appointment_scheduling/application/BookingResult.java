package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.Appointment;

/** Outcome of {@link BookAppointment#book}: confirmed by the calendar, or stored locally. */
public sealed interface BookingResult {

  /**
   * Returns the stored appointment.
   *
   * @return the stored appointment
   */
  Appointment appointment();

  /**
   * The external calendar acknowledged the booking.
   *
   * @param appointment the stored appointment
   */
  record Booked(Appointment appointment) implements BookingResult {}

  /**
   * The external calendar was down; the booking is stored locally and no booking is lost.
   *
   * @param appointment the stored appointment
   */
  record Degraded(Appointment appointment) implements BookingResult {}
}
