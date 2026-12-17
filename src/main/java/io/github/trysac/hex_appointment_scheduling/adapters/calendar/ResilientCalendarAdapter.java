package io.github.trysac.hex_appointment_scheduling.adapters.calendar;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.trysac.hex_appointment_scheduling.application.CalendarPort;
import io.github.trysac.hex_appointment_scheduling.application.CalendarUnavailableException;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;
import java.time.Duration;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Wraps a raw external calendar with Resilience4j retry and a circuit breaker.
 *
 * <p>Resilience lives only here, never in the domain or the use cases.
 */
public final class ResilientCalendarAdapter implements CalendarPort {

  /** Attempts per call, including the first one; the retry makes 3 attempts. */
  public static final int MAX_ATTEMPTS = 3;

  /** Failures that open the circuit breaker. */
  public static final int FAILURE_THRESHOLD = 5;

  /** Size of the circuit breaker's sliding window, in calls. */
  public static final int WINDOW_SIZE = 10;

  private final ExternalCalendarClient client;
  private final CircuitBreaker circuitBreaker;
  private final Retry retry;

  /**
   * Creates the adapter from explicit Resilience4j objects.
   *
   * @param client the raw external calendar
   * @param circuitBreaker the breaker guarding the calls
   * @param retry the retry policy applied to failed calls
   * @throws NullPointerException when an argument is null
   */
  public ResilientCalendarAdapter(
      ExternalCalendarClient client, CircuitBreaker circuitBreaker, Retry retry) {
    this.client = Objects.requireNonNull(client, "client");
    this.circuitBreaker = Objects.requireNonNull(circuitBreaker, "circuitBreaker");
    this.retry = Objects.requireNonNull(retry, "retry");
  }

  /**
   * Creates the adapter with the documented defaults.
   *
   * @param client the raw external calendar
   * @return the adapter
   * @throws NullPointerException when {@code client} is null
   */
  public static ResilientCalendarAdapter withDefaults(ExternalCalendarClient client) {
    Objects.requireNonNull(client, "client");
    CircuitBreakerConfig breakerConfig =
        CircuitBreakerConfig.custom()
            .failureRateThreshold(50.0f)
            .slidingWindowSize(WINDOW_SIZE)
            .minimumNumberOfCalls(FAILURE_THRESHOLD)
            .build();
    RetryConfig retryConfig =
        RetryConfig.custom()
            .maxAttempts(MAX_ATTEMPTS)
            .waitDuration(Duration.ZERO)
            .retryExceptions(ExternalCalendarException.class)
            .build();
    CircuitBreaker breaker = CircuitBreaker.of("calendar", breakerConfig);
    Retry calendarRetry = Retry.of("calendar", retryConfig);
    return new ResilientCalendarAdapter(client, breaker, calendarRetry);
  }

  /**
   * Reserves the slot with retry and circuit breaking.
   *
   * @param id the appointment identity, for correlation
   * @param slot the slot to reserve
   * @return the acknowledgement of the external system
   * @throws NullPointerException when an argument is null
   * @throws CalendarUnavailableException when the calendar is down or the breaker is open
   */
  @Override
  public CalendarPort.CalendarAck reserve(AppointmentId id, TimeSlot slot) {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(slot, "slot");
    Supplier<CalendarPort.CalendarAck> retryable =
        Retry.decorateSupplier(retry, () -> client.reserve(id, slot));
    Supplier<CalendarPort.CalendarAck> guarded =
        CircuitBreaker.decorateSupplier(circuitBreaker, retryable);
    try {
      return guarded.get();
    } catch (CallNotPermittedException rejected) {
      throw new CalendarUnavailableException(rejected);
    } catch (ExternalCalendarException failure) {
      throw new CalendarUnavailableException(failure);
    }
  }

  /**
   * Returns the current state of the circuit breaker.
   *
   * @return the breaker state
   */
  public CircuitBreaker.State state() {
    return circuitBreaker.getState();
  }
}
