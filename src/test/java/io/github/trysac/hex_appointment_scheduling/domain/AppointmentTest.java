package io.github.trysac.hex_appointment_scheduling.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the appointment aggregate and its invariants. */
class AppointmentTest {

  private static final AppointmentId ID = new AppointmentId("appointment-1");
  private static final CustomerName ALICE = new CustomerName("Alice");
  private static final LocalDateTime NOW = LocalDateTime.of(2025, 6, 1, 8, 0);

  private static TimeSlot slotAt(String start, String end) {
    LocalDate day = LocalDate.of(2025, 6, 2);
    return new TimeSlot(
        LocalDateTime.of(day, LocalTime.parse(start)), LocalDateTime.of(day, LocalTime.parse(end)));
  }

  @Test
  void theCancellationLeadTimeIsTwentyFourHours() {
    assertEquals(Duration.ofHours(24), Appointment.CANCELLATION_LEAD_TIME);
  }

  @Test
  void bookingRaisesAnEventAndStartsConfirmed() {
    Appointment appointment = Appointment.book(ID, slotAt("09:00", "09:30"), ALICE, true, NOW);
    assertEquals(Appointment.Status.CONFIRMED, appointment.status());
    List<DomainEvent> events = appointment.pullEvents();
    assertEquals(1, events.size());
    DomainEvent.AppointmentBooked booked =
        assertInstanceOf(DomainEvent.AppointmentBooked.class, events.get(0));
    assertEquals(ID, booked.appointmentId());
    assertEquals(slotAt("09:00", "09:30"), booked.slot());
    assertEquals(NOW, booked.occurredAt());
    assertTrue(appointment.pullEvents().isEmpty());
  }

  @Test
  void aDegradedBookingStartsPendingSync() {
    Appointment appointment = Appointment.book(ID, slotAt("09:00", "09:30"), ALICE, false, NOW);
    assertEquals(Appointment.Status.PENDING_SYNC, appointment.status());
  }

  @Test
  void cancellingExactlyTwentyFourHoursBeforeStartIsAllowed() {
    Appointment appointment = Appointment.book(ID, slotAt("09:00", "09:30"), ALICE, true, NOW);
    appointment.pullEvents();
    appointment.cancel(LocalDateTime.of(2025, 6, 1, 9, 0));
    assertEquals(Appointment.Status.CANCELLED, appointment.status());
    DomainEvent.AppointmentCancelled cancelled =
        assertInstanceOf(DomainEvent.AppointmentCancelled.class, appointment.pullEvents().get(0));
    assertEquals(ID, cancelled.appointmentId());
  }

  @Test
  void cancellingLessThanTwentyFourHoursBeforeStartIsRejected() {
    Appointment appointment = Appointment.book(ID, slotAt("09:00", "09:30"), ALICE, true, NOW);
    LocalDateTime late = LocalDateTime.of(2025, 6, 1, 9, 1);
    LateCancellationException error =
        assertThrows(LateCancellationException.class, () -> appointment.cancel(late));
    assertEquals("LATE_CANCELLATION", error.getCode());
    assertEquals(Appointment.Status.CONFIRMED, appointment.status());
  }

  @Test
  void cancellingAfterTheStartIsRejected() {
    Appointment appointment = Appointment.book(ID, slotAt("09:00", "09:30"), ALICE, true, NOW);
    assertThrows(
        LateCancellationException.class,
        () -> appointment.cancel(LocalDateTime.of(2025, 6, 2, 9, 15)));
  }

  @Test
  void cancellingTwiceIsRejected() {
    Appointment appointment = Appointment.book(ID, slotAt("09:00", "09:30"), ALICE, true, NOW);
    appointment.cancel(NOW);
    assertThrows(IllegalStateException.class, () -> appointment.cancel(NOW));
  }

  @Test
  void cancelledAppointmentsNeverConflict() {
    Appointment appointment = Appointment.book(ID, slotAt("09:00", "09:30"), ALICE, true, NOW);
    appointment.cancel(NOW);
    assertFalse(appointment.conflictsWith(slotAt("09:00", "09:30"), BufferPolicy.ofMinutes(0)));
  }

  @Test
  void conflictsFollowTheBufferPolicy() {
    Appointment appointment = Appointment.book(ID, slotAt("09:00", "09:30"), ALICE, true, NOW);
    assertTrue(appointment.conflictsWith(slotAt("09:35", "10:00"), BufferPolicy.ofMinutes(10)));
    assertFalse(appointment.conflictsWith(slotAt("09:40", "10:00"), BufferPolicy.ofMinutes(10)));
  }

  @Test
  void equalityIsByIdentity() {
    Appointment first = Appointment.book(ID, slotAt("09:00", "09:30"), ALICE, true, NOW);
    Appointment second =
        Appointment.book(ID, slotAt("11:00", "11:30"), new CustomerName("Bob"), true, NOW);
    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
  }

  @Test
  void rejectsNullArguments() {
    TimeSlot slot = slotAt("09:00", "09:30");
    assertThrows(NullPointerException.class, () -> Appointment.book(null, slot, ALICE, true, NOW));
    assertThrows(NullPointerException.class, () -> Appointment.book(ID, null, ALICE, true, NOW));
    assertThrows(NullPointerException.class, () -> Appointment.book(ID, slot, null, true, NOW));
    assertThrows(NullPointerException.class, () -> Appointment.book(ID, slot, ALICE, true, null));
    Appointment appointment = Appointment.book(ID, slot, ALICE, true, NOW);
    assertThrows(NullPointerException.class, () -> appointment.cancel(null));
    assertThrows(
        NullPointerException.class, () -> appointment.conflictsWith(null, BufferPolicy.DEFAULT));
    assertThrows(NullPointerException.class, () -> appointment.conflictsWith(slot, null));
  }
}
