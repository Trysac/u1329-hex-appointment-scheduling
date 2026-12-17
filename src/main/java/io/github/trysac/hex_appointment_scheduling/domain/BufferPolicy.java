package io.github.trysac.hex_appointment_scheduling.domain;

import java.time.Duration;
import java.util.Objects;

/**
 * Safety distance kept between two appointments.
 *
 * <p>With a buffer of 10 minutes, 09:00-09:30 blocks 09:35 and not 09:40.
 *
 * @param buffer the non-negative buffer duration
 */
public record BufferPolicy(Duration buffer) {

  /** Default policy of 10 minutes. */
  public static final BufferPolicy DEFAULT = ofMinutes(10);

  /**
   * Validates the buffer.
   *
   * @throws NullPointerException when {@code buffer} is null
   * @throws IllegalArgumentException when {@code buffer} is negative
   */
  public BufferPolicy {
    Objects.requireNonNull(buffer, "buffer");
    if (buffer.isNegative()) {
      throw new IllegalArgumentException("buffer must not be negative");
    }
  }

  /**
   * Creates a policy from minutes.
   *
   * @param minutes the non-negative number of minutes
   * @return the policy
   */
  public static BufferPolicy ofMinutes(long minutes) {
    return new BufferPolicy(Duration.ofMinutes(minutes));
  }
}
