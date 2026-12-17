package io.github.trysac.hex_appointment_scheduling.bootstrap;

import io.github.trysac.hex_appointment_scheduling.adapters.calendar.ExternalCalendarClient;
import io.github.trysac.hex_appointment_scheduling.adapters.calendar.ResilientCalendarAdapter;
import io.github.trysac.hex_appointment_scheduling.adapters.calendar.SimulatedCalendarClient;
import io.github.trysac.hex_appointment_scheduling.adapters.events.InMemoryEventPublisher;
import io.github.trysac.hex_appointment_scheduling.adapters.persistence.InMemoryAppointmentRepository;
import io.github.trysac.hex_appointment_scheduling.application.AppointmentRepository;
import io.github.trysac.hex_appointment_scheduling.application.BookAppointment;
import io.github.trysac.hex_appointment_scheduling.application.BookAppointmentUseCase;
import io.github.trysac.hex_appointment_scheduling.application.CalendarPort;
import io.github.trysac.hex_appointment_scheduling.application.CancelAppointment;
import io.github.trysac.hex_appointment_scheduling.application.CancelAppointmentUseCase;
import io.github.trysac.hex_appointment_scheduling.application.DomainEventPublisher;
import io.github.trysac.hex_appointment_scheduling.domain.BufferPolicy;
import java.time.Clock;
import java.util.Objects;

/**
 * Wires the layers together: ports, adapters and use cases.
 *
 * <p>This is the composition root; only it knows every concrete adapter.
 */
public final class SchedulingApp {

  private final BookAppointment bookAppointment;
  private final CancelAppointment cancelAppointment;
  private final AppointmentRepository repository;
  private final DomainEventPublisher eventPublisher;

  private SchedulingApp(
      BookAppointment bookAppointment,
      CancelAppointment cancelAppointment,
      AppointmentRepository repository,
      DomainEventPublisher eventPublisher) {
    this.bookAppointment = bookAppointment;
    this.cancelAppointment = cancelAppointment;
    this.repository = repository;
    this.eventPublisher = eventPublisher;
  }

  /**
   * Wires the application against a simulated calendar.
   *
   * @param clock the source of time
   * @return the wired application
   * @throws NullPointerException when {@code clock} is null
   */
  public static SchedulingApp withSimulatedCalendar(Clock clock) {
    return withCalendar(clock, new SimulatedCalendarClient());
  }

  /**
   * Wires the application against an external calendar client.
   *
   * @param clock the source of time
   * @param client the raw external calendar
   * @return the wired application
   * @throws NullPointerException when an argument is null
   */
  public static SchedulingApp withCalendar(Clock clock, ExternalCalendarClient client) {
    Objects.requireNonNull(clock, "clock");
    Objects.requireNonNull(client, "client");
    InMemoryAppointmentRepository repository = new InMemoryAppointmentRepository();
    InMemoryEventPublisher publisher = new InMemoryEventPublisher();
    CalendarPort calendar = ResilientCalendarAdapter.withDefaults(client);
    return new SchedulingApp(
        new BookAppointmentUseCase(repository, calendar, publisher, clock, BufferPolicy.DEFAULT),
        new CancelAppointmentUseCase(repository, publisher, clock),
        repository,
        publisher);
  }

  /**
   * Returns the booking use case.
   *
   * @return the booking inbound port
   */
  public BookAppointment bookAppointment() {
    return bookAppointment;
  }

  /**
   * Returns the cancellation use case.
   *
   * @return the cancellation inbound port
   */
  public CancelAppointment cancelAppointment() {
    return cancelAppointment;
  }

  /**
   * Returns the local appointment store.
   *
   * @return the appointment repository
   */
  public AppointmentRepository repository() {
    return repository;
  }

  /**
   * Returns the event publisher.
   *
   * @return the domain event publisher
   */
  public DomainEventPublisher eventPublisher() {
    return eventPublisher;
  }
}
