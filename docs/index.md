---
title: hex-appointment-scheduling
description: Appointment scheduling with a DDD core and a resilient calendar adapter.
---

# hex-appointment-scheduling

Appointment scheduling where the domain owns availability, overlap and cancellation rules,
and Resilience4j-based resilience lives only in the calendar adapter.

- **Overlap rule**: two appointments overlap when they share at least `1` minute; with a
  `10`-minute buffer, `09:00-09:30` blocks `09:35` and not `09:40`.
- **Cancellation rule**: cancelling less than `24` hours before the start throws
  `LateCancellationException`.
- **Resilience**: the circuit breaker opens after `5` failures in a window of `10` calls;
  retry makes `3` attempts.
- **No lost bookings**: with the calendar down, `BookAppointment` returns
  `BookingResult.Degraded` and stores the booking locally.
- **Deterministic**: time comes from an injected `Clock`.

The project is hexagonal: `domain`, `application`, `adapters` and `bootstrap` packages, with
dependencies pointing strictly inward and ArchUnit enforcing the rules. See
[docs/ARCHITECTURE.md](ARCHITECTURE.md) and [docs/dominio.md](dominio.md).

MIT licence.
