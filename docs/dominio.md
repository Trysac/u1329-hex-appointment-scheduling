# Domain model (dominio)

This page is the domain record of `hex-appointment-scheduling`: the ubiquitous language, the
aggregates with their invariants, and the context map. It is written in English despite its
file name.

## Ubiquitous language

| Term | Meaning |
|---|---|
| **Appointment** | Aggregate root: a time slot reserved for a customer. |
| **Time slot** | A half-open range `[start, end)` on the local time line, at least `1` minute long. |
| **Overlap** | Two slots overlap when they share at least `1` minute. |
| **Buffer** | Safety distance kept between appointments; the default policy is `10` minutes. |
| **Conflict** | A candidate slot conflicts with an appointment when it overlaps the appointment's slot widened by the buffer. |
| **Booking** | The act of reserving a free slot for a customer. |
| **Degraded booking** | A booking stored locally while the external calendar is down; it is never lost. |
| **Cancellation lead time** | The minimum time between cancelling and the start of the appointment: `24` hours. |
| **Late cancellation** | A cancellation attempted with less than `24` hours of lead time; rejected. |
| **Calendar** | The external system that confirms bookings; real providers are out of scope. |
| **Domain event** | An immutable fact raised by the aggregate (`AppointmentBooked`, `AppointmentCancelled`). |

## Aggregates and invariants

### Appointment (aggregate root)

Invariants, enforced by the aggregate itself:

1. The identity (`AppointmentId`) is present, 1..64 characters.
2. The slot is a valid `TimeSlot` (at least `1` minute, `end` after `start`).
3. The customer name is present, 1..100 characters.
4. Cancellation requires at least `24` hours of lead time before the start; otherwise the
   aggregate raises `LateCancellationException` and keeps its status.
5. A cancelled appointment is final: cancelling again is rejected.
6. A cancelled appointment never conflicts with a candidate slot.
7. Every state change raises exactly one domain event, in order.

Value objects: `AppointmentId`, `TimeSlot`, `CustomerName`, `BufferPolicy` — immutable records
that validate themselves in their compact constructor.

### Status

- `CONFIRMED` — the external calendar acknowledged the booking.
- `PENDING_SYNC` — degraded booking, stored locally until the calendar is reachable again.
- `CANCELLED` — cancelled by the customer.

## Context map

```
            books / cancels
 callers ─────────────────────► Scheduling context
                                   │
                                   │ CalendarPort (outbound, anti-corruption via adapter)
                                   ▼
                          External calendar system (simulated)
```

The scheduling context is self-contained: it owns appointments and their rules, and talks to
the calendar only through the `CalendarPort` outbound port. Resilience (retry, circuit breaker)
is an adapter concern and never leaks into the domain.
