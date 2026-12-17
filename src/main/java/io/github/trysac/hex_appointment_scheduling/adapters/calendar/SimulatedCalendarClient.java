package io.github.trysac.hex_appointment_scheduling.adapters.calendar;

import io.github.trysac.hex_appointment_scheduling.application.CalendarPort;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import io.github.trysac.hex_appointment_scheduling.domain.TimeSlot;

/**
 * Deterministic stand-in for a real calendar provider (out of scope).
 *
 * <p>It acknowledges every reservation unless told to fail or to time out.
 */
public final class SimulatedCalendarClient implements ExternalCalendarClient {

  private volatile boolean failing;
  private volatile boolean timingOut;

  /** Creates a healthy simulated calendar: it acknowledges every reservation. */
  public SimulatedCalendarClient() {}

  /**
   * Reserves the slot in the simulated system.
   *
   * @param id the appointment identity, for correlation
   * @param slot the slot to reserve
   * @return the acknowledgement
   * @throws ExternalCalendarException when the simulated calendar fails or times out
   */
  @Override
  public CalendarPort.CalendarAck reserve(AppointmentId id, TimeSlot slot) {
    if (failing) {
      throw new ExternalCalendarException("simulated calendar is down");
    }
    if (timingOut) {
      throw new ExternalCalendarException.Timeout();
    }
    return new CalendarPort.CalendarAck(id);
  }

  /**
   * Makes the simulated calendar fail every call, or behave again.
   *
   * @param failing true to fail every call
   */
  public void setFailing(boolean failing) {
    this.failing = failing;
  }

  /**
   * Makes the simulated calendar time out on every call, or behave again.
   *
   * @param timingOut true to time out on every call
   */
  public void setTimingOut(boolean timingOut) {
    this.timingOut = timingOut;
  }
}
