package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.Appointment;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

/** Cancels appointments by identity, enforcing the domain cancellation rules. */
public final class CancelAppointmentUseCase implements CancelAppointment {

  private final AppointmentRepository repository;
  private final DomainEventPublisher events;
  private final Clock clock;

  /**
   * Creates the use case.
   *
   * @param repository the local appointment store
   * @param events the event publisher
   * @param clock the source of time
   * @throws NullPointerException when an argument is null
   */
  public CancelAppointmentUseCase(
      AppointmentRepository repository, DomainEventPublisher events, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.events = Objects.requireNonNull(events, "events");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Cancels the appointment.
   *
   * @param command the cancellation request
   * @throws NullPointerException when {@code command} is null
   * @throws AppointmentNotFoundException when no appointment has the requested identity
   * @throws io.github.trysac.hex_appointment_scheduling.domain.LateCancellationException when less
   *     than 24 hours remain before the start
   */
  @Override
  public void cancel(CancelCommand command) {
    Objects.requireNonNull(command, "command");
    Appointment appointment =
        repository
            .findById(command.id())
            .orElseThrow(() -> new AppointmentNotFoundException(command.id()));
    appointment.cancel(LocalDateTime.now(clock));
    repository.save(appointment);
    appointment.pullEvents().forEach(events::publish);
  }
}
