# Security notes

## Threat model

`io.github.trysac:hex-appointment-scheduling` is a library with in-memory adapters and a simulated calendar; it performs no real network or disk I/O.

Defended:

- Public constructors and methods reject `null` with `NullPointerException` (`Objects.requireNonNull`).
- `AppointmentId` strips and accepts only `1..64` characters; `CustomerName` strips and accepts only `1..100`; `TimeSlot` requires `end` at least `1` minute after `start`; `BufferPolicy` rejects negative durations; in-memory caps must be at least `1`.
- `SchedulingException` carries a stable code of `1..64` characters. The concrete codes are `APPOINTMENT_NOT_FOUND`, `CALENDAR_UNAVAILABLE`, `LATE_CANCELLATION` and `OVERLAPPING_APPOINTMENT`.
- `ResilientCalendarAdapter` retries raw calendar failures (`3` attempts, no wait) and opens the circuit breaker after `5` failures in a window of `10` calls at a `50%` failure-rate threshold; an open breaker fails fast without calling the client.
- Memory is bounded: `InMemoryAppointmentRepository` defaults to `1000` entries and evicts the oldest on a new identity when full; `InMemoryEventPublisher` defaults to `256` events and drops the oldest when full. Both are synchronized.
- `Text.normalize` trims, lower-cases with `Locale.ROOT`, and throws `BlankInputException` for blank input.

Not defended:

- There is no authentication, authorization or rate limiting; any caller can use the public API.
- There is no encryption at rest or in transit, no secret storage and no credential handling. The library has no real calendar provider, notifications, UI or synchronisation of `PENDING_SYNC` bookings.
- Error messages can include the appointment id (at most `64` characters), the requested `TimeSlot`, or the remaining lead time. `CalendarUnavailableException` adds only the simple class name of the cause, not request data.
- Validation covers the documented string lengths, slot ordering and buffer sign; it does not validate time-zone policy, calendar-provider semantics or `LocalDateTime` ranges beyond `end` being after `start`.

## Publishing

The repository contains no release credentials. Any future publishing must keep signing keys and registry tokens out of the repository and CI logs.
