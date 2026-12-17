package io.github.trysac.hex_appointment_scheduling.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Aggregate root of the scheduling domain: a slot booked for a customer.
 *
 * <p>The aggregate enforces its own invariants; cancelling needs a 24-hour lead time.
 *
 * <p>Every state change raises a domain event.
 */
public final class Appointment {

  /** Minimum lead time before the start within which cancelling is no longer allowed. */
  public static final Duration CANCELLATION_LEAD_TIME = Duration.ofHours(24);

  /** Lifecycle of an appointment. */
  public enum Status {
    /** The external calendar acknowledged the booking. */
    CONFIRMED,

    /** Stored locally while the external calendar is unavailable. */
    PENDING_SYNC,

    /** Cancelled by the customer. */
    CANCELLED
  }

  private final AppointmentId id;
  private final TimeSlot slot;
  private final CustomerName customer;
  private Status status;
  private final List<DomainEvent> pendingEvents = new ArrayList<>();

  private Appointment(AppointmentId id, TimeSlot slot, CustomerName customer, Status status) {
    this.id = id;
    this.slot = slot;
    this.customer = customer;
    this.status = status;
  }

  /**
   * Books a new appointment.
   *
   * @param id the appointment identity
   * @param slot the requested slot
   * @param customer the customer
   * @param calendarConfirmed whether the external calendar acknowledged the booking
   * @param now the current moment, from the injected clock
   * @return the new aggregate
   * @throws NullPointerException when an argument is null
   */
  public static Appointment book(
      AppointmentId id,
      TimeSlot slot,
      CustomerName customer,
      boolean calendarConfirmed,
      LocalDateTime now) {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(slot, "slot");
    Objects.requireNonNull(customer, "customer");
    Objects.requireNonNull(now, "now");
    Appointment appointment =
        new Appointment(
            id, slot, customer, calendarConfirmed ? Status.CONFIRMED : Status.PENDING_SYNC);
    appointment.pendingEvents.add(new DomainEvent.AppointmentBooked(id, slot, now));
    return appointment;
  }

  /**
   * Cancels this appointment.
   *
   * @param now the current moment, from the injected clock
   * @throws NullPointerException when {@code now} is null
   * @throws LateCancellationException when less than 24 hours remain before the start
   * @throws IllegalStateException when the appointment is already cancelled
   */
  public void cancel(LocalDateTime now) {
    Objects.requireNonNull(now, "now");
    if (status == Status.CANCELLED) {
      throw new IllegalStateException("appointment is already cancelled");
    }
    Duration leadTime = Duration.between(now, slot.start());
    if (leadTime.isNegative() || leadTime.compareTo(CANCELLATION_LEAD_TIME) < 0) {
      throw new LateCancellationException(leadTime);
    }
    status = Status.CANCELLED;
    pendingEvents.add(new DomainEvent.AppointmentCancelled(id, now));
  }

  /**
   * Returns whether a candidate slot conflicts with this appointment under the buffer policy.
   *
   * <p>A cancelled appointment never conflicts.
   *
   * @param candidate the requested slot
   * @param buffer the buffer policy
   * @return true when the candidate is blocked by this appointment
   * @throws NullPointerException when an argument is null
   */
  public boolean conflictsWith(TimeSlot candidate, BufferPolicy buffer) {
    Objects.requireNonNull(candidate, "candidate");
    Objects.requireNonNull(buffer, "buffer");
    return status != Status.CANCELLED && slot.overlapsWith(candidate, buffer);
  }

  /**
   * Returns the events raised since the last call, in order, and forgets them.
   *
   * @return the pending domain events, oldest first
   */
  public List<DomainEvent> pullEvents() {
    List<DomainEvent> events = List.copyOf(pendingEvents);
    pendingEvents.clear();
    return events;
  }

  /**
   * Returns the identity of this appointment.
   *
   * @return the appointment identity
   */
  public AppointmentId id() {
    return id;
  }

  /**
   * Returns the booked slot.
   *
   * @return the booked slot
   */
  public TimeSlot slot() {
    return slot;
  }

  /**
   * Returns the customer.
   *
   * @return the customer name
   */
  public CustomerName customer() {
    return customer;
  }

  /**
   * Returns the current status.
   *
   * @return the current lifecycle status
   */
  public Status status() {
    return status;
  }

  /**
   * Equality is by identity: two appointments are the same when their ids are.
   *
   * @param obj the object to compare with
   * @return true when {@code obj} is the same appointment
   */
  @Override
  public boolean equals(Object obj) {
    return obj instanceof Appointment other && other.id.equals(id);
  }

  /**
   * Returns the hash code of the identity.
   *
   * @return the identity hash code
   */
  @Override
  public int hashCode() {
    return id.hashCode();
  }
}
