package io.github.trysac.hex_appointment_scheduling.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.trysac.hex_appointment_scheduling.adapters.calendar.SimulatedCalendarClient;
import io.github.trysac.hex_appointment_scheduling.adapters.events.InMemoryEventPublisher;
import io.github.trysac.hex_appointment_scheduling.application.BookAppointment;
import io.github.trysac.hex_appointment_scheduling.application.BookingResult;
import io.github.trysac.hex_appointment_scheduling.application.CancelAppointment;
import io.github.trysac.hex_appointment_scheduling.domain.Appointment;
import io.github.trysac.hex_appointment_scheduling.domain.CustomerName;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/** Tests of the composition root. */
class SchedulingAppTest {

  private static final Clock CLOCK =
      Clock.fixed(LocalDateTime.of(2025, 6, 1, 8, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

  private static BookAppointment.BookCommand command() {
    return new BookAppointment.BookCommand(
        new TimeSlot(LocalDateTime.of(2025, 6, 2, 9, 0), LocalDateTime.of(2025, 6, 2, 9, 30)),
        new CustomerName("Alice"));
  }

  @Test
  void wiresTheUseCasesAgainstASimulatedCalendar() {
    SchedulingApp app = SchedulingApp.withSimulatedCalendar(CLOCK);
    BookingResult result = app.bookAppointment().book(command());
    BookingResult.Booked booked = assertInstanceOf(BookingResult.Booked.class, result);
    Appointment stored = booked.appointment();
    assertEquals(stored, app.repository().findById(stored.id()).orElseThrow());
    app.cancelAppointment().cancel(new CancelAppointment.CancelCommand(stored.id()));
    assertEquals(
        Appointment.Status.CANCELLED,
        app.repository().findById(stored.id()).orElseThrow().status());
    InMemoryEventPublisher publisher = (InMemoryEventPublisher) app.eventPublisher();
    assertEquals(2, publisher.published().size());
  }

  @Test
  void noBookingIsLostWhenTheCalendarIsDown() {
    SimulatedCalendarClient client = new SimulatedCalendarClient();
    client.setFailing(true);
    SchedulingApp app = SchedulingApp.withCalendar(CLOCK, client);
    BookingResult result = app.bookAppointment().book(command());
    BookingResult.Degraded degraded = assertInstanceOf(BookingResult.Degraded.class, result);
    assertEquals(Appointment.Status.PENDING_SYNC, degraded.appointment().status());
    assertTrue(app.repository().findById(degraded.appointment().id()).isPresent());
  }

  @Test
  void rejectsNullWiringArguments() {
    assertThrows(
        NullPointerException.class,
        () -> SchedulingApp.withCalendar(null, new SimulatedCalendarClient()));
    assertThrows(NullPointerException.class, () -> SchedulingApp.withCalendar(CLOCK, null));
  }
}
