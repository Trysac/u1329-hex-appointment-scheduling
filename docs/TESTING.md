# Testing

## Running

```sh
mvn test
```

The suite is JUnit 5 and lives under `src/test/java/io/github/trysac/hex_appointment_scheduling/`.

## Policy

- Tests use hand-written fakes of the ports and a fixed `Clock`; `ResilientCalendarAdapterTest` uses a counting client and `SimulatedCalendarClient`.
- No test calls a live calendar, a network service, the system clock or a container.
- Tests assert observable effects: returned values, statuses, stored appointments, published events and thrown exceptions.
- The adapter tests exercise the documented Resilience4j constants: `MAX_ATTEMPTS = 3`, `FAILURE_THRESHOLD = 5`, `WINDOW_SIZE = 10`.

## Tiers

All tests in the files shown are local JUnit 5 tests. There is no separate conformance tier or external-service setup in this repository.

## Layout

- `src/test/java/io/github/trysac/hex_appointment_scheduling/adapters/InMemoryStoresTest.java` covers `InMemoryAppointmentRepository` and `InMemoryEventPublisher`: store and find, overwrite by identity, FIFO eviction when the cap is reached, rejection of `null` and a cap below `1`; for the publisher, keeping the newest events and rejecting invalid use.
- `src/test/java/io/github/trysac/hex_appointment_scheduling/adapters/calendar/ResilientCalendarAdapterTest.java` covers the Resilience4j adapter and `SimulatedCalendarClient`: documented constants, successful pass-through, `3` retry attempts, recovery after failures, timeouts, the breaker opening after `5` failures in a window of `10`, fail-fast when open, `withDefaults`, `null` arguments and the simulated failure/timeout toggles.
- `src/test/java/io/github/trysac/hex_appointment_scheduling/application/BookAppointmentUseCaseTest.java` covers `BookAppointmentUseCase` with fakes: booking a free slot, the `10`-minute buffer blocking `09:35` but not `09:40`, and degraded booking when the calendar is down.
