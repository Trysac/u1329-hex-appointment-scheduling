package io.github.trysac.hex_appointment_scheduling.domain;

import java.time.LocalDateTime;

/**
 * Domain events raised by the appointment aggregate, in the order they occurred.
 *
 * <p>Events are immutable facts; they never carry data beyond the appointment and its slot.
 */
public sealed interface DomainEvent {

  /**
   * Returns the appointment the event refers to.
   *
   * @return the appointment identity
   */
  AppointmentId appointmentId();

  /**
   * Returns the moment the event occurred, from the injected clock.
   *
   * @return the occurrence moment
   */
  LocalDateTime occurredAt();

  /**
   * An appointment was booked.
   *
   * @param appointmentId the booked appointment
   * @param slot the booked slot
   * @param occurredAt the moment of booking
   */
  record AppointmentBooked(AppointmentId appointmentId, TimeSlot slot, LocalDateTime occurredAt)
      implements DomainEvent {}

  /**
   * An appointment was cancelled.
   *
   * @param appointmentId the cancelled appointment
   * @param occurredAt the moment of cancellation
   */
  record AppointmentCancelled(AppointmentId appointmentId, LocalDateTime occurredAt)
      implements DomainEvent {}
}
