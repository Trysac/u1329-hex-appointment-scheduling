# hex-appointment-scheduling

[![CI](https://github.com/Trysac/u1329-hex-appointment-scheduling/actions/workflows/ci.yml/badge.svg)](https://github.com/Trysac/u1329-hex-appointment-scheduling/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/license/mit)

Scheduling apps mix retry logic with booking rules. Here overlap rules stay in the domain and resilience lives only in the calendar adapter.

- Two appointments overlap when they share at least `1` minute; with a buffer of `10` minutes, `09:00-09:30` blocks `09:35` and not `09:40`.
- Cancelling less than `24` hours before the start throws `LateCancellationException`.
- The circuit breaker opens after `5` failures in a window of `10` calls; retry makes `3` attempts.
- With the calendar down, `BookAppointment` returns `BookingResult.Degraded` and stores the booking locally.
- Time comes from an injected `Clock`; tests use fixed clocks and simulated calendars.

## Installation

The artifact is not on Maven Central yet. Build it from the source (Java 21, Maven 3.9):

```bash
git clone https://github.com/Trysac/u1329-hex-appointment-scheduling
cd u1329-hex-appointment-scheduling
mvn install -DskipTests
```

```xml
<dependency>
  <groupId>io.github.trysac</groupId>
  <artifactId>hex-appointment-scheduling</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Usage

```java
import io.github.trysac.hex_appointment_scheduling.bootstrap.SchedulingApp;
import io.github.trysac.hex_appointment_scheduling.application.BookAppointment;
import io.github.trysac.hex_appointment_scheduling.application.BookingResult;
import io.github.trysac.hex_appointment_scheduling.domain.CustomerName;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;
import java.time.*;
Clock clock = Clock.fixed(Instant.parse("2025-06-01T08:00:00Z"), ZoneOffset.UTC);
SchedulingApp app = SchedulingApp.withSimulatedCalendar(clock);
BookingResult result = app.bookAppointment().book(new BookAppointment.BookCommand(
    new TimeSlot(LocalDateTime.parse("2025-06-02T09:00"), LocalDateTime.parse("2025-06-02T09:30")), new CustomerName("Alice")));
```

`BookAppointment.book` returns a sealed `BookingResult`: `Booked` when the external calendar acknowledged the slot, `Degraded` when the calendar was unavailable and the appointment was stored locally with status `PENDING_SYNC`. `CancelAppointment.cancel` enforces the domain cancellation rules.

## Public API

- Domain: `AppointmentId` accepts `1..64` characters after stripping; `CustomerName` accepts `1..100`; `TimeSlot` is half-open and requires `end` at least `1` minute after `start`; `BufferPolicy` rejects negative durations, and `BufferPolicy.DEFAULT` is `10` minutes. `Appointment` has `Status.CONFIRMED`, `Status.PENDING_SYNC` and `Status.CANCELLED`; `cancel(LocalDateTime)` enforces `CANCELLATION_LEAD_TIME` of `24` hours, throws `LateCancellationException` too late and `IllegalStateException` when already cancelled. A cancelled appointment never conflicts. `DomainEvent` is sealed with `AppointmentBooked` and `AppointmentCancelled`.
- Application: `BookAppointment.book(BookCommand)` returns `BookingResult.Booked` or `BookingResult.Degraded`; overlap throws `OverlappingAppointmentException`. `CancelAppointment.cancel(CancelCommand)` throws `AppointmentNotFoundException` for an unknown id and `LateCancellationException` inside the lead time. Ports are `CalendarPort` (with `CalendarAck`), `AppointmentRepository` and `DomainEventPublisher`. Calendar outages are reported as `CalendarUnavailableException` with code `CALENDAR_UNAVAILABLE`.
- Adapters: `ResilientCalendarAdapter.withDefaults(ExternalCalendarClient)` uses `MAX_ATTEMPTS = 3`, `FAILURE_THRESHOLD = 5`, `WINDOW_SIZE = 10` and a `50%` failure-rate threshold; an open breaker fails fast with `CalendarUnavailableException`. `SimulatedCalendarClient` has `setFailing` and `setTimingOut`. `InMemoryAppointmentRepository` defaults to `1000` entries and evicts the oldest on a new identity when full; `InMemoryEventPublisher` defaults to `256` events and drops the oldest when full. Caps below `1` are rejected.
- Bootstrap: `SchedulingApp.withSimulatedCalendar(Clock)` and `SchedulingApp.withCalendar(Clock, ExternalCalendarClient)` wire the in-memory repository, in-memory publisher, resilient calendar and both use cases. `SchedulingApp` exposes `bookAppointment()`, `cancelAppointment()`, `repository()` and `eventPublisher()`.
- Limits: persistence and events are in memory only; there is no real calendar provider, notification channel, UI or synchronisation of `PENDING_SYNC` bookings. Security limits are in [docs/SECURITY.md](docs/SECURITY.md).

## How to verify

```bash
mvn test
```

The tests use JUnit 5, hand-written fakes, a fixed `Clock` and the simulated calendar; no test calls a live calendar, network, or system clock.

## Design

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — package layers, ports and adapters, decisions in the source.
- [docs/TESTING.md](docs/TESTING.md) — tests present in `src/test/java`.
- [docs/PROJECT.md](docs/PROJECT.md) — objective, scope and out-of-scope.
- [docs/SECURITY.md](docs/SECURITY.md) — defended and not defended limits.

## License

MIT — see [LICENSE](LICENSE).
