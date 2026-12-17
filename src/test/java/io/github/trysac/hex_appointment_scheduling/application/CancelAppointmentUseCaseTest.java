package io.github.trysac.hex_appointment_scheduling.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.trysac.hex_appointment_scheduling.domain.Appointment;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.CustomerName;
import io.github.trysac.hex_appointment_scheduling.domain.DomainEvent;
import io.github.trysac.hex_appointment_scheduling.domain.LateCancellationException;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Tests of the cancellation use case with hand-written fakes of the ports. */
class CancelAppointmentUseCaseTest {

  private static Clock fixedClockAt(LocalDateTime moment) {
    return Clock.fixed(moment.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
  }

  private static TimeSlot slot(String start, String end) {
    LocalDate day = LocalDate.of(2025, 6, 2);
    return new TimeSlot(
        LocalDateTime.of(day, LocalTime.parse(start)), LocalDateTime.of(day, LocalTime.parse(end)));
  }

  private static Appointment storedAppointment() {
    Appointment booked =
        Appointment.book(
            new AppointmentId("a1"),
            slot("09:00", "09:30"),
            new CustomerName("Alice"),
            true,
            LocalDateTime.of(2025, 6, 1, 8, 0));
    booked.pullEvents();
    return booked;
  }

  @Test
  void cancelsAnAppointmentWithEnoughLeadTime() {
    FakeRepository repository = new FakeRepository();
    FakePublisher publisher = new FakePublisher();
    repository.save(storedAppointment());
    CancelAppointment useCase =
        new CancelAppointmentUseCase(
            repository, publisher, fixedClockAt(LocalDateTime.of(2025, 6, 1, 8, 0)));
    useCase.cancel(new CancelAppointment.CancelCommand(new AppointmentId("a1")));
    assertEquals(
        Appointment.Status.CANCELLED,
        repository.findById(new AppointmentId("a1")).orElseThrow().status());
    assertInstanceOf(DomainEvent.AppointmentCancelled.class, publisher.published.get(0));
  }

  @Test
  void rejectsCancellingLessThanTwentyFourHoursBeforeStart() {
    FakeRepository repository = new FakeRepository();
    repository.save(storedAppointment());
    // 23 hours 59 minutes before the 2025-06-02 09:00 start
    CancelAppointment useCase =
        new CancelAppointmentUseCase(
            repository, new FakePublisher(), fixedClockAt(LocalDateTime.of(2025, 6, 1, 9, 1)));
    LateCancellationException error =
        assertThrows(
            LateCancellationException.class,
            () -> useCase.cancel(new CancelAppointment.CancelCommand(new AppointmentId("a1"))));
    assertEquals("LATE_CANCELLATION", error.getCode());
    assertEquals(
        Appointment.Status.CONFIRMED,
        repository.findById(new AppointmentId("a1")).orElseThrow().status());
  }

  @Test
  void rejectsUnknownAppointments() {
    CancelAppointment useCase =
        new CancelAppointmentUseCase(
            new FakeRepository(),
            new FakePublisher(),
            fixedClockAt(LocalDateTime.of(2025, 6, 1, 8, 0)));
    AppointmentNotFoundException error =
        assertThrows(
            AppointmentNotFoundException.class,
            () ->
                useCase.cancel(new CancelAppointment.CancelCommand(new AppointmentId("missing"))));
    assertEquals("APPOINTMENT_NOT_FOUND", error.getCode());
  }

  @Test
  void rejectsNullArguments() {
    Clock clock = fixedClockAt(LocalDateTime.of(2025, 6, 1, 8, 0));
    CancelAppointment useCase =
        new CancelAppointmentUseCase(new FakeRepository(), new FakePublisher(), clock);
    assertThrows(NullPointerException.class, () -> useCase.cancel(null));
    assertThrows(
        NullPointerException.class,
        () -> new CancelAppointmentUseCase(null, new FakePublisher(), clock));
  }

  private static final class FakeRepository implements AppointmentRepository {

    final Map<AppointmentId, Appointment> stored = new LinkedHashMap<>();

    @Override
    public void save(Appointment appointment) {
      stored.put(appointment.id(), appointment);
    }

    @Override
    public Optional<Appointment> findById(AppointmentId id) {
      return Optional.ofNullable(stored.get(id));
    }

    @Override
    public List<Appointment> findAll() {
      return List.copyOf(stored.values());
    }
  }

  private static final class FakePublisher implements DomainEventPublisher {

    final List<DomainEvent> published = new ArrayList<>();

    @Override
    public void publish(DomainEvent event) {
      published.add(event);
    }
  }
}
