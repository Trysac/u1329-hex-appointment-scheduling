package io.github.trysac.hex_appointment_scheduling.domain;

import java.util.Objects;

/**
 * Name of the customer an appointment is booked for.
 *
 * @param value the trimmed name, 1..100 characters
 */
public record CustomerName(String value) {

  private static final int MAX_LENGTH = 100;

  /**
   * Validates the name.
   *
   * @throws NullPointerException when {@code value} is null
   * @throws IllegalArgumentException when {@code value} is blank or longer than 100 characters
   */
  public CustomerName {
    Objects.requireNonNull(value, "value");
    value = value.strip();
    if (value.isEmpty() || value.length() > MAX_LENGTH) {
      throw new IllegalArgumentException("name must be 1..100 characters");
    }
  }
}
