package io.github.trysac.hex_appointment_scheduling.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Identity of an appointment.
 *
 * @param value the opaque identifier, 1..64 characters after trimming
 */
public record AppointmentId(String value) {

  private static final int MAX_LENGTH = 64;

  /**
   * Validates the identifier.
   *
   * @throws NullPointerException when {@code value} is null
   * @throws IllegalArgumentException when {@code value} is blank or longer than 64 characters
   */
  public AppointmentId {
    Objects.requireNonNull(value, "value");
    value = value.strip();
    if (value.isEmpty() || value.length() > MAX_LENGTH) {
      throw new IllegalArgumentException("value must be 1..64 characters");
    }
  }

  /**
   * Returns a new random identifier.
   *
   * @return a fresh identifier
   */
  public static AppointmentId newId() {
    return new AppointmentId(UUID.randomUUID().toString());
  }

  /**
   * Returns the identifier text.
   *
   * @return the identifier value
   */
  @Override
  public String toString() {
    return value;
  }
}
