package io.github.trysac.hex_appointment_scheduling.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.trysac.hex_appointment_scheduling.domain.Appointment;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.BufferPolicy;
import io.github.trysac.hex_appointment_scheduling.domain.CustomerName;
import io.github.trysac.hex_appointment_scheduling.domain.DomainEvent;
import io.github.trysac.hex_appointment_scheduling.domain.OverlappingAppointmentException;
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

/** Tests of the booking use case with hand-written fakes of the ports. */
class BookAppointmentUseCaseTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2025, 6, 1, 8, 0);
  private static final Clock CLOCK = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

  private static TimeSlot slot(String start, String end) {
    LocalDate day = LocalDate.of(2025, 6, 2);
    return new TimeSlot(
        LocalDateTime.of(day, LocalTime.parse(start)), LocalDateTime.of(day, LocalTime.parse(end)));
  }

  private static BookAppointment.BookCommand command(String start, String end) {
    return new BookAppointment.BookCommand(slot(start, end), new CustomerName("Alice"));
  }

  @Test
  void booksAFreeSlot() {
    FakeRepository repository = new FakeRepository();
    FakeCalendar calendar = new FakeCalendar();
    FakePublisher publisher = new FakePublisher();
    BookAppointment useCase =
        new BookAppointmentUseCase(repository, calendar, publisher, CLOCK, BufferPolicy.DEFAULT);
    BookingResult result = useCase.book(command("09:00", "09:30"));
    BookingResult.Booked booked = assertInstanceOf(BookingResult.Booked.class, result);
    assertEquals(Appointment.Status.CONFIRMED, booked.appointment().status());
    assertEquals(1, calendar.calls);
    assertEquals(
        booked.appointment(), repository.findById(booked.appointment().id()).orElseThrow());
    assertInstanceOf(DomainEvent.AppointmentBooked.class, publisher.published.get(0));
  }

  @Test
  void aBufferOfTenMinutesBlocksNineThirtyFiveButNotNineForty() {
    FakeRepository repository = new FakeRepository();
    repository.save(
        Appointment.book(
            new AppointmentId("existing"),
            slot("09:00", "09:30"),
            new CustomerName("Bob"),
            true,
            NOW));
    BookAppointment useCase =
        new BookAppointmentUseCase(
            repository, new FakeCalendar(), new FakePublisher(), CLOCK, BufferPolicy.DEFAULT);
    assertThrows(
        OverlappingAppointmentException.class, () -> useCase.book(command("09:35", "10:00")));
    BookingResult free = useCase.book(command("09:40", "10:00"));
    assertInstanceOf(BookingResult.Booked.class, free);
  }

  @Test
  void withTheCalendarDownTheBookingIsDegradedAndStoredLocally() {
    FakeRepository repository = new FakeRepository();
    FakeCalendar calendar = new FakeCalendar();
    calendar.down = true;
    FakePublisher publisher = new FakePublisher();
    BookAppointment useCase =
        new BookAppointmentUseCase(repository, calendar, publisher, CLOCK, BufferPolicy.DEFAULT);
    BookingResult result = useCase.book(command("09:00", "09:30"));
    BookingResult.Degraded degraded = assertInstanceOf(BookingResult.Degraded.class, result);
    Appointment stored = degraded.appointment();
    assertEquals(Appointment.Status.PENDING_SYNC, stored.status());
    // no booking is lost: the degraded booking is in the local store
    assertEquals(stored, repository.findById(stored.id()).orElseThrow());
    assertInstanceOf(DomainEvent.AppointmentBooked.class, publisher.published.get(0));
  }

  @Test
  void everyOutcomeCanBeMatchedWithoutADefaultCase() {
    FakeCalendar calendar = new FakeCalendar();
    BookAppointment useCase =
        new BookAppointmentUseCase(
            new FakeRepository(), calendar, new FakePublisher(), CLOCK, BufferPolicy.DEFAULT);
    assertEquals("booked", describe(useCase.book(command("09:00", "09:30"))));
    calendar.down = true;
    assertEquals("degraded", describe(useCase.book(command("11:00", "11:30"))));
  }

  private static String describe(BookingResult result) {
    return switch (result) {
      case BookingResult.Booked ignored -> "booked";
      case BookingResult.Degraded ignored -> "degraded";
    };
  }

  @Test
  void cancelledAppointmentsFreeTheirSlot() {
    FakeRepository repository = new FakeRepository();
    BookAppointment useCase =
        new BookAppointmentUseCase(
            repository, new FakeCalendar(), new FakePublisher(), CLOCK, BufferPolicy.DEFAULT);
    BookingResult first = useCase.book(command("09:00", "09:30"));
    first.appointment().cancel(NOW);
    repository.save(first.appointment());
    BookingResult again = useCase.book(command("09:00", "09:30"));
    assertInstanceOf(BookingResult.Booked.class, again);
  }

  @Test
  void rejectsNullArguments() {
    BookAppointment useCase =
        new BookAppointmentUseCase(
            new FakeRepository(),
            new FakeCalendar(),
            new FakePublisher(),
            CLOCK,
            BufferPolicy.DEFAULT);
    assertThrows(NullPointerException.class, () -> useCase.book(null));
    assertThrows(
        NullPointerException.class,
        () ->
            new BookAppointmentUseCase(
                null, new FakeCalendar(), new FakePublisher(), CLOCK, BufferPolicy.DEFAULT));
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

  private static final class FakeCalendar implements CalendarPort {

    int calls;
    boolean down;

    @Override
    public CalendarAck reserve(AppointmentId id, TimeSlot requestedSlot) {
      calls++;
      if (down) {
        throw new CalendarUnavailableException();
      }
      return new CalendarAck(id);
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
