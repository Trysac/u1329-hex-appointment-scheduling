package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.Appointment;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.BufferPolicy;
import io.github.trysac.hex_appointment_scheduling.domain.OverlappingAppointmentException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

/** Books appointments: overlap rules stay in the domain, resilience lives in the adapter. */
public final class BookAppointmentUseCase implements BookAppointment {

  private final AppointmentRepository repository;
  private final CalendarPort calendar;
  private final DomainEventPublisher events;
  private final Clock clock;
  private final BufferPolicy bufferPolicy;

  /**
   * Creates the use case.
   *
   * @param repository the local appointment store
   * @param calendar the external calendar port
   * @param events the event publisher
   * @param clock the source of time
   * @param bufferPolicy the buffer policy for conflict detection
   * @throws NullPointerException when an argument is null
   */
  public BookAppointmentUseCase(
      AppointmentRepository repository,
      CalendarPort calendar,
      DomainEventPublisher events,
      Clock clock,
      BufferPolicy bufferPolicy) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.calendar = Objects.requireNonNull(calendar, "calendar");
    this.events = Objects.requireNonNull(events, "events");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.bufferPolicy = Objects.requireNonNull(bufferPolicy, "bufferPolicy");
  }

  /**
   * Books the requested slot.
   *
   * @param command the booking request
   * @return the booking outcome
   * @throws NullPointerException when {@code command} is null
   * @throws OverlappingAppointmentException when the slot conflicts with an existing appointment
   */
  @Override
  public BookingResult book(BookCommand command) {
    Objects.requireNonNull(command, "command");
    for (Appointment existing : repository.findAll()) {
      if (existing.conflictsWith(command.slot(), bufferPolicy)) {
        throw new OverlappingAppointmentException(command.slot());
      }
    }
    AppointmentId id = AppointmentId.newId();
    boolean confirmed;
    try {
      calendar.reserve(id, command.slot());
      confirmed = true;
    } catch (CalendarUnavailableException calendarDown) {
      confirmed = false;
    }
    Appointment appointment =
        Appointment.book(
            id, command.slot(), command.customer(), confirmed, LocalDateTime.now(clock));
    repository.save(appointment);
    appointment.pullEvents().forEach(events::publish);
    return confirmed
        ? new BookingResult.Booked(appointment)
        : new BookingResult.Degraded(appointment);
  }
}
