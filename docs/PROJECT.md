# Project record

## Objective

Appointment scheduling with DDD (availability, overlaps, cancellations) and Resilience4j adapters to a simulated external calendar.

## Scope

- In scope: the public API documented in [README.md](../README.md): `BookAppointment`, `CancelAppointment`, sealed `BookingResult`, `CalendarPort`, the domain model (`Appointment`, `TimeSlot`, `BufferPolicy`, `AppointmentId`, `CustomerName`, sealed `DomainEvent`), the in-memory repository and event publisher, the Resilience4j calendar adapter, the simulated calendar client and the `SchedulingApp` composition root.
- In scope: the JUnit 5 tests under `src/test/java` for the adapters and the booking use case.
- Out of scope: real calendar providers, notifications, a UI, inbound web/messaging adapters, and synchronising `PENDING_SYNC` bookings after calendar recovery.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 1698467 / 169844 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.0076 |

## Factory run u1329 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-17 | generation | glm-5.3 | yes | 1124 | 116968 | 0 | 5120 | 0.5176 |
| 2026-12-17 | fix-1 | glm-5.3 | no | 102808 | 10436 | 0 | 300800 | 0.2681 |
| 2026-12-17 | fix-2 | glm-5.3 | no | 41228 | 399 | 0 | 61632 | 0.0755 |
| 2026-12-17 | audit | deepseek-v4.1-flash-1017 | no | 280128 | 27992 | 0 | 883200 | 0.1229 |
| 2026-12-17 | docs | deepseek-v4.1-flash-1017 | no | 22427 | 14049 | 0 | 0 | 0.0236 |

Total: $1.0076. Prices: huawei line, as measured by its adapter. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).

### Run summary

| Field | Value |
|---|---|
| Configuration | config-2 |
| Generation model | glm-5.3 |
| Generation effort | low |
| Fix rounds | 2 |
| Elapsed (queue to ready) | 630.4 min |

| Round | Gate results |
|---|---|
| 0 | format ok, lint failed |
| 1 | format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit ok, osv ok |
| 2 | format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit ok, osv ok |
