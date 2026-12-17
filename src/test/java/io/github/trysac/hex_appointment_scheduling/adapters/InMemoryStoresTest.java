package io.github.trysac.hex_appointment_scheduling.adapters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.trysac.hex_appointment_scheduling.adapters.events.InMemoryEventPublisher;
import io.github.trysac.hex_appointment_scheduling.adapters.persistence.InMemoryAppointmentRepository;
import io.github.trysac.hex_appointment_scheduling.domain.Appointment;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.CustomerName;
import io.github.trysac.hex_appointment_scheduling.domain.DomainEvent;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the in-memory outbound adapters. */
class InMemoryStoresTest {

  private static Appointment appointment(String id) {
    return Appointment.book(
        new AppointmentId(id),
        new TimeSlot(LocalDateTime.of(2025, 6, 2, 9, 0), LocalDateTime.of(2025, 6, 2, 9, 30)),
        new CustomerName("Alice"),
        true,
        LocalDateTime.of(2025, 6, 1, 8, 0));
  }

  @Test
  void storesAndFindsAppointments() {
    InMemoryAppointmentRepository repository = new InMemoryAppointmentRepository();
    Appointment first = appointment("a1");
    repository.save(first);
    assertEquals(first, repository.findById(new AppointmentId("a1")).orElseThrow());
    assertEquals(List.of(first), repository.findAll());
  }

  @Test
  void savingAgainOverwritesByIdentity() {
    InMemoryAppointmentRepository repository = new InMemoryAppointmentRepository(2);
    Appointment first = appointment("a1");
    repository.save(first);
    repository.save(appointment("a2"));
    first.cancel(LocalDateTime.of(2025, 6, 1, 8, 0));
    repository.save(first);
    assertEquals(2, repository.findAll().size());
    assertEquals(
        Appointment.Status.CANCELLED,
        repository.findById(new AppointmentId("a1")).orElseThrow().status());
  }

  @Test
  void evictsTheOldestEntryWhenFull() {
    InMemoryAppointmentRepository repository = new InMemoryAppointmentRepository(2);
    repository.save(appointment("a1"));
    repository.save(appointment("a2"));
    repository.save(appointment("a3"));
    assertEquals(2, repository.findAll().size());
    assertTrue(repository.findById(new AppointmentId("a1")).isEmpty());
    assertTrue(repository.findById(new AppointmentId("a3")).isPresent());
  }

  @Test
  void rejectsInvalidRepositoryUse() {
    InMemoryAppointmentRepository repository = new InMemoryAppointmentRepository();
    assertThrows(NullPointerException.class, () -> repository.save(null));
    assertThrows(NullPointerException.class, () -> repository.findById(null));
    assertThrows(IllegalArgumentException.class, () -> new InMemoryAppointmentRepository(0));
  }

  @Test
  void theEventPublisherKeepsTheNewestEvents() {
    InMemoryEventPublisher publisher = new InMemoryEventPublisher(2);
    DomainEvent first =
        new DomainEvent.AppointmentCancelled(
            new AppointmentId("a1"), LocalDateTime.of(2025, 6, 1, 8, 0));
    DomainEvent second =
        new DomainEvent.AppointmentCancelled(
            new AppointmentId("a2"), LocalDateTime.of(2025, 6, 1, 8, 1));
    DomainEvent third =
        new DomainEvent.AppointmentCancelled(
            new AppointmentId("a3"), LocalDateTime.of(2025, 6, 1, 8, 2));
    publisher.publish(first);
    publisher.publish(second);
    publisher.publish(third);
    assertEquals(List.of(second, third), publisher.published());
  }

  @Test
  void rejectsInvalidPublisherUse() {
    InMemoryEventPublisher publisher = new InMemoryEventPublisher();
    assertThrows(NullPointerException.class, () -> publisher.publish(null));
    assertThrows(IllegalArgumentException.class, () -> new InMemoryEventPublisher(0));
  }
}
