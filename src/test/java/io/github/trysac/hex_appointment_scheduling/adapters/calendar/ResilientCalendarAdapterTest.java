package io.github.trysac.hex_appointment_scheduling.adapters.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.trysac.hex_appointment_scheduling.application.CalendarPort;
import io.github.trysac.hex_appointment_scheduling.application.CalendarUnavailableException;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

/** Tests of the Resilience4j adapter with deterministic simulated calendars. */
class ResilientCalendarAdapterTest {

  private static final AppointmentId ID = new AppointmentId("appointment-1");

  private static TimeSlot slot(String start, String end) {
    LocalDate day = LocalDate.of(2025, 6, 2);
    return new TimeSlot(
        LocalDateTime.of(day, LocalTime.parse(start)), LocalDateTime.of(day, LocalTime.parse(end)));
  }

  private static Retry retry() {
    RetryConfig config =
        RetryConfig.custom()
            .maxAttempts(ResilientCalendarAdapter.MAX_ATTEMPTS)
            .waitDuration(Duration.ZERO)
            .retryExceptions(ExternalCalendarException.class)
            .build();
    return Retry.of("test", config);
  }

  private static CircuitBreaker breaker() {
    CircuitBreakerConfig config =
        CircuitBreakerConfig.custom()
            .failureRateThreshold(50.0f)
            .slidingWindowSize(ResilientCalendarAdapter.WINDOW_SIZE)
            .minimumNumberOfCalls(ResilientCalendarAdapter.FAILURE_THRESHOLD)
            .build();
    return CircuitBreaker.of("test", config);
  }

  private static ResilientCalendarAdapter adapterWith(
      ExternalCalendarClient client, CircuitBreaker circuitBreaker) {
    return new ResilientCalendarAdapter(client, circuitBreaker, retry());
  }

  @Test
  void thePolicyMatchesTheDocumentedConstants() {
    assertEquals(3, ResilientCalendarAdapter.MAX_ATTEMPTS);
    assertEquals(5, ResilientCalendarAdapter.FAILURE_THRESHOLD);
    assertEquals(10, ResilientCalendarAdapter.WINDOW_SIZE);
  }

  @Test
  void successfulCallsPassThrough() {
    CountingClient client = new CountingClient();
    ResilientCalendarAdapter adapter = adapterWith(client, breaker());
    CalendarPort.CalendarAck ack = adapter.reserve(ID, slot("09:00", "09:30"));
    assertEquals(ID, ack.appointmentId());
    assertEquals(1, client.attempts);
    assertEquals(CircuitBreaker.State.CLOSED, adapter.state());
  }

  @Test
  void retryMakesThreeAttemptsBeforeGivingUp() {
    CountingClient client = new CountingClient();
    client.failuresRemaining = Integer.MAX_VALUE;
    ResilientCalendarAdapter adapter = adapterWith(client, breaker());
    CalendarUnavailableException error =
        assertThrows(
            CalendarUnavailableException.class, () -> adapter.reserve(ID, slot("09:00", "09:30")));
    assertEquals("CALENDAR_UNAVAILABLE", error.getCode());
    assertEquals(3, client.attempts);
  }

  @Test
  void retryRecoversWhenTheCalendarComesBack() {
    CountingClient client = new CountingClient();
    client.failuresRemaining = 2;
    ResilientCalendarAdapter adapter = adapterWith(client, breaker());
    assertEquals(ID, adapter.reserve(ID, slot("09:00", "09:30")).appointmentId());
    assertEquals(3, client.attempts);
  }

  @Test
  void timeoutsAreRetiedLikeFailures() {
    CountingClient client = new CountingClient();
    client.timingOut = true;
    ResilientCalendarAdapter adapter = adapterWith(client, breaker());
    assertThrows(
        CalendarUnavailableException.class, () -> adapter.reserve(ID, slot("09:00", "09:30")));
    assertEquals(3, client.attempts);
  }

  @Test
  void theBreakerOpensAfterFiveFailuresInAWindowOfTenCalls() {
    CountingClient client = new CountingClient();
    client.failuresRemaining = Integer.MAX_VALUE;
    ResilientCalendarAdapter adapter = adapterWith(client, breaker());
    for (int call = 1; call < ResilientCalendarAdapter.FAILURE_THRESHOLD; call++) {
      assertThrows(
          CalendarUnavailableException.class, () -> adapter.reserve(ID, slot("09:00", "09:30")));
      assertEquals(CircuitBreaker.State.CLOSED, adapter.state());
    }
    assertThrows(
        CalendarUnavailableException.class, () -> adapter.reserve(ID, slot("09:00", "09:30")));
    assertEquals(CircuitBreaker.State.OPEN, adapter.state());
    assertEquals(15, client.attempts);
  }

  @Test
  void anOpenBreakerFailsFastWithoutCallingTheCalendar() {
    CountingClient client = new CountingClient();
    client.failuresRemaining = Integer.MAX_VALUE;
    ResilientCalendarAdapter adapter = adapterWith(client, breaker());
    for (int call = 0; call < ResilientCalendarAdapter.FAILURE_THRESHOLD; call++) {
      assertThrows(
          CalendarUnavailableException.class, () -> adapter.reserve(ID, slot("09:00", "09:30")));
    }
    int attemptsAfterOpening = client.attempts;
    assertThrows(
        CalendarUnavailableException.class, () -> adapter.reserve(ID, slot("09:00", "09:30")));
    assertEquals(attemptsAfterOpening, client.attempts);
  }

  @Test
  void withDefaultsUsesTheDocumentedPolicy() {
    CountingClient client = new CountingClient();
    client.failuresRemaining = Integer.MAX_VALUE;
    ResilientCalendarAdapter adapter = ResilientCalendarAdapter.withDefaults(client);
    for (int call = 0; call < ResilientCalendarAdapter.FAILURE_THRESHOLD; call++) {
      assertThrows(
          CalendarUnavailableException.class, () -> adapter.reserve(ID, slot("09:00", "09:30")));
    }
    assertEquals(CircuitBreaker.State.OPEN, adapter.state());
  }

  @Test
  void rejectsNullArguments() {
    CountingClient client = new CountingClient();
    ResilientCalendarAdapter adapter = ResilientCalendarAdapter.withDefaults(client);
    assertThrows(NullPointerException.class, () -> adapter.reserve(null, slot("09:00", "09:30")));
    assertThrows(NullPointerException.class, () -> adapter.reserve(ID, null));
    assertThrows(
        NullPointerException.class, () -> new ResilientCalendarAdapter(null, breaker(), retry()));
    assertThrows(
        NullPointerException.class, () -> new ResilientCalendarAdapter(client, null, retry()));
    assertThrows(
        NullPointerException.class, () -> new ResilientCalendarAdapter(client, breaker(), null));
    assertThrows(NullPointerException.class, () -> ResilientCalendarAdapter.withDefaults(null));
  }

  @Test
  void theSimulatedCalendarAcknowledgesUntilItIsToldToFailOrTimeOut() {
    SimulatedCalendarClient client = new SimulatedCalendarClient();
    assertEquals(ID, client.reserve(ID, slot("09:00", "09:30")).appointmentId());
    client.setFailing(true);
    assertThrows(ExternalCalendarException.class, () -> client.reserve(ID, slot("09:00", "09:30")));
    client.setFailing(false);
    client.setTimingOut(true);
    assertThrows(
        ExternalCalendarException.Timeout.class, () -> client.reserve(ID, slot("09:00", "09:30")));
    client.setTimingOut(false);
    assertEquals(ID, client.reserve(ID, slot("09:00", "09:30")).appointmentId());
  }

  /** Raw calendar that fails a configurable number of times before succeeding. */
  private static final class CountingClient implements ExternalCalendarClient {

    int attempts;
    int failuresRemaining;
    boolean timingOut;

    @Override
    public CalendarPort.CalendarAck reserve(AppointmentId id, TimeSlot requestedSlot) {
      attempts++;
      if (timingOut) {
        throw new ExternalCalendarException.Timeout();
      }
      if (failuresRemaining > 0) {
        failuresRemaining--;
        throw new ExternalCalendarException("simulated failure");
      }
      return new CalendarPort.CalendarAck(id);
    }
  }
}
