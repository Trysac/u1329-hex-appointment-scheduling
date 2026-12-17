# Architecture

`hex-appointment-scheduling` is a hexagonal (ports and adapters) library with a domain-driven
core. The build is a single Maven module; the layers are top-level packages under
`io.github.trysac.hex_appointment_scheduling`.

## Layers

| Package | Role | May import |
|---|---|---|
| `domain` | The model: aggregates, value objects, domain events, domain errors. Pure JDK. | JDK only |
| `application` | Use cases and ports (inbound: `BookAppointment`, `CancelAppointment`; outbound: `CalendarPort`, `AppointmentRepository`, `DomainEventPublisher`). | `domain` |
| `adapters` | Outbound adapters: `ResilientCalendarAdapter` with a simulated client, in-memory persistence, in-memory event buffer. | `application`, `domain` |
| `bootstrap` | The composition root `SchedulingApp`. | everything |

Dependencies always point inward. ArchUnit tests (`ArchitectureTest`) enforce the rules in
every local gate: framework-free domain, inward dependencies, ports as interfaces, adapters
never called by the domain or the application.

## Decisions

The main decision — single module, packages as layers — is recorded as an ADR in
`docs/decisions/`. Further decisions:

### Chosen adapters

- **Persistence**: in-memory `AppointmentRepository` capped at 1000 entries (FIFO eviction),
  for tests and demos; a real store would be another adapter.
- **Calendar**: `ResilientCalendarAdapter` wraps a raw `ExternalCalendarClient` with
  Resilience4j; `SimulatedCalendarClient` stands in for a real provider (out of scope).
- **Events**: in-memory publisher that keeps the newest 256 events.
- **Inbound adapters** (web, messaging, UI) are out of scope; callers use the use-case ports.

### Event handling

Aggregates raise events into an internal buffer; the use cases drain the buffer with
`pullEvents()` after saving and hand the events to the `DomainEventPublisher` port. The
aggregate never publishes itself, so no caller's failure can leak into the model, and the use
case stays the only transaction boundary.

### Resilience policy

Retry makes `3` attempts with no wait between them; the circuit breaker opens after `5`
failures in a window of `10` calls (`failureRateThreshold` 50%, `minimumNumberOfCalls` 5).
When the calendar is down the adapter throws `CalendarUnavailableException`; `BookAppointment`
then stores the booking locally and returns `BookingResult.Degraded` — no booking is lost.

### Degraded mode

Degraded bookings are stored with status `PENDING_SYNC` in the local repository. Synchronising
them with the calendar once it recovers is intentionally out of scope, as are real calendar
providers, notifications and a UI.

## Testing

- Domain tests: plain JUnit 5 plus jqwik properties, no framework, no I/O.
- Application tests: hand-written fakes of the ports, fixed `Clock`.
- Adapter tests: deterministic simulated calendars (failures and timeouts are thrown, never
  slept); Resilience4j objects are created with the documented configuration.
- Architecture tests: ArchUnit, run in every local gate.

Time always comes from an injected `Clock`; no test reads the system clock or the network.
