package io.github.trysac.hex_appointment_scheduling.application;

import io.github.trysac.hex_appointment_scheduling.domain.Appointment;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import java.util.List;
import java.util.Optional;

/**
 * Outbound port that stores appointments.
 *
 * <p>The repository is the local source of truth: bookings made while the calendar is down are
 * stored here so that no booking is lost.
 */
public interface AppointmentRepository {

  /**
   * Stores the appointment, creating or overwriting it by identity.
   *
   * @param appointment the aggregate to store
   * @throws NullPointerException when {@code appointment} is null
   */
  void save(Appointment appointment);

  /**
   * Finds an appointment by identity.
   *
   * @param id the identity
   * @return the appointment, or empty when it does not exist
   */
  Optional<Appointment> findById(AppointmentId id);

  /**
   * Returns every stored appointment.
   *
   * @return all stored appointments
   */
  List<Appointment> findAll();
}
