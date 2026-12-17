package io.github.trysac.hex_appointment_scheduling.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A half-open time range in which an appointment takes place.
 *
 * <p>Two slots overlap when they share at least 1 minute.
 *
 * @param start the inclusive start
 * @param end the exclusive end, at least 1 minute after {@code start}
 */
public record TimeSlot(LocalDateTime start, LocalDateTime end) {

  /** The minimum shared time for two slots to count as overlapping. */
  private static final Duration MINIMUM_OVERLAP = Duration.ofMinutes(1);

  /**
   * Validates the slot.
   *
   * @throws NullPointerException when {@code start} or {@code end} is null
   * @throws IllegalArgumentException when {@code end} is not at least 1 minute after start
   */
  public TimeSlot {
    Objects.requireNonNull(start, "start");
    Objects.requireNonNull(end, "end");
    if (Duration.between(start, end).compareTo(MINIMUM_OVERLAP) < 0) {
      throw new IllegalArgumentException("end must be at least 1 minute after start");
    }
  }

  /**
   * Returns whether this slot and {@code other} share at least 1 minute.
   *
   * <p>This slot is widened by the buffer on both sides before the check.
   *
   * @param other the candidate slot
   * @param buffer the buffer policy applied to this slot
   * @return true when the two slots conflict
   * @throws NullPointerException when an argument is null
   */
  public boolean overlapsWith(TimeSlot other, BufferPolicy buffer) {
    Objects.requireNonNull(other, "other");
    Objects.requireNonNull(buffer, "buffer");
    LocalDateTime from = later(start.minus(buffer.buffer()), other.start);
    LocalDateTime to = earlier(end.plus(buffer.buffer()), other.end);
    return !to.isBefore(from.plus(MINIMUM_OVERLAP));
  }

  /**
   * Returns the duration of this slot.
   *
   * @return {@code end} minus {@code start}
   */
  public Duration duration() {
    return Duration.between(start, end);
  }

  private static LocalDateTime later(LocalDateTime first, LocalDateTime second) {
    return first.isAfter(second) ? first : second;
  }

  private static LocalDateTime earlier(LocalDateTime first, LocalDateTime second) {
    return first.isBefore(second) ? first : second;
  }
}
