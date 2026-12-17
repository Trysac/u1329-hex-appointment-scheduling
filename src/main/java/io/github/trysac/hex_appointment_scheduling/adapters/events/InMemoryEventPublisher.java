package io.github.trysac.hex_appointment_scheduling.adapters.events;

import io.github.trysac.hex_appointment_scheduling.application.DomainEventPublisher;
import io.github.trysac.hex_appointment_scheduling.domain.DomainEvent;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import java.util.Queue;

/**
 * Keeps the latest domain events in memory, for tests, demos and auditing.
 *
 * <p>The buffer is capped: when full, the oldest event is dropped.
 */
public final class InMemoryEventPublisher implements DomainEventPublisher {

  /** Default cap of buffered events. */
  public static final int DEFAULT_MAX_EVENTS = 256;

  private final Queue<DomainEvent> events = new ArrayDeque<>();
  private final int maxEvents;

  /** Creates the publisher with the default cap of {@value #DEFAULT_MAX_EVENTS} events. */
  public InMemoryEventPublisher() {
    this(DEFAULT_MAX_EVENTS);
  }

  /**
   * Creates the publisher with an explicit cap.
   *
   * @param maxEvents the maximum number of buffered events
   * @throws IllegalArgumentException when {@code maxEvents} is less than 1
   */
  public InMemoryEventPublisher(int maxEvents) {
    if (maxEvents < 1) {
      throw new IllegalArgumentException("maxEvents must be at least 1");
    }
    this.maxEvents = maxEvents;
  }

  /**
   * Publishes one event by buffering it.
   *
   * @param event the event to publish
   * @throws NullPointerException when {@code event} is null
   */
  @Override
  public synchronized void publish(DomainEvent event) {
    Objects.requireNonNull(event, "event");
    if (events.size() >= maxEvents) {
      events.poll();
    }
    events.add(event);
  }

  /**
   * Returns the buffered events, oldest first.
   *
   * @return the buffered events
   */
  public synchronized List<DomainEvent> published() {
    return List.copyOf(events);
  }
}
