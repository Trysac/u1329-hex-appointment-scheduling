# Single Maven module with packages as hexagonal layers

Status: accepted (generated, pending human review)

## Context

The build is fixed to one Maven module, but the library must follow hexagonal architecture and DDD: a framework-free domain, ports as interfaces, adapters on the outside, and a single composition root. Multi-module separation is not available.

## Decision

Organize the module as four top-level packages under io.github.trysac.hex_appointment_scheduling: domain (pure JDK: aggregates, value objects, events, errors), application (BookAppointment/CancelAppointment use cases plus the CalendarPort, AppointmentRepository and DomainEventPublisher ports), adapters (Resilience4j calendar adapter with a simulated client, in-memory persistence and event buffer) and bootstrap (the SchedulingApp composition root). Dependencies point strictly inward; ArchUnit tests run in every local gate and enforce the layer rules, the framework-free domain and interface-only ports.

## Consequences

No multi-module build overhead and a single publishable artifact; the boundaries are enforced by the ArchUnit gate rather than by the compiler, so a new adapter only touches adapters plus bootstrap. The request's further decisions (chosen adapters, event handling, resilience policy) are recorded in docs/ARCHITECTURE.md because only the factory writes docs/decisions/.
