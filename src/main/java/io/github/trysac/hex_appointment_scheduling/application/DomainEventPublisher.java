package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.DomainEvent;

/**
 * Outbound port that delivers domain events raised by the aggregates.
 *
 * <p>Publishing is best-effort: one consumer's failure never breaks a use case.
 */
public interface DomainEventPublisher {

  /**
   * Publishes one event.
   *
   * @param event the event to publish
   * @throws NullPointerException when {@code event} is null
   */
  void publish(DomainEvent event);
}
