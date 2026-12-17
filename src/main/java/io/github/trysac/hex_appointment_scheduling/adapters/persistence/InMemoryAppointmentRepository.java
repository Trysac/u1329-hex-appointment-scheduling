package io.github.trysac.hex_appointment_scheduling.adapters.persistence;

import io.github.trysac.hex_appointment_scheduling.application.AppointmentRepository;
import io.github.trysac.hex_appointment_scheduling.domain.Appointment;
import io.github.trysac.hex_appointment_scheduling.domain.AppointmentId;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * In-memory appointment store for tests and demos.
 *
 * <p>The store is capped: when full, saving a new identity evicts the oldest entry.
 */
public final class InMemoryAppointmentRepository implements AppointmentRepository {

  /** Default cap of stored appointments. */
  public static final int DEFAULT_MAX_ENTRIES = 1000;

  private final Map<AppointmentId, Appointment> entries = new LinkedHashMap<>();
  private final int maxEntries;

  /** Creates the store with the default cap of {@value #DEFAULT_MAX_ENTRIES} entries. */
  public InMemoryAppointmentRepository() {
    this(DEFAULT_MAX_ENTRIES);
  }

  /**
   * Creates the store with an explicit cap.
   *
   * @param maxEntries the maximum number of stored appointments
   * @throws IllegalArgumentException when {@code maxEntries} is less than 1
   */
  public InMemoryAppointmentRepository(int maxEntries) {
    if (maxEntries < 1) {
      throw new IllegalArgumentException("maxEntries must be at least 1");
    }
    this.maxEntries = maxEntries;
  }

  /**
   * Stores the appointment, creating or overwriting it by identity.
   *
   * @param appointment the aggregate to store
   * @throws NullPointerException when {@code appointment} is null
   */
  @Override
  public synchronized void save(Appointment appointment) {
    Objects.requireNonNull(appointment, "appointment");
    if (!entries.containsKey(appointment.id()) && entries.size() >= maxEntries) {
      Iterator<AppointmentId> oldest = entries.keySet().iterator();
      oldest.next();
      oldest.remove();
    }
    entries.put(appointment.id(), appointment);
  }

  /**
   * Finds an appointment by identity.
   *
   * @param id the identity
   * @return the appointment, or empty when it does not exist
   * @throws NullPointerException when {@code id} is null
   */
  @Override
  public synchronized Optional<Appointment> findById(AppointmentId id) {
    Objects.requireNonNull(id, "id");
    return Optional.ofNullable(entries.get(id));
  }

  /**
   * Returns every stored appointment.
   *
   * @return all stored appointments
   */
  @Override
  public synchronized List<Appointment> findAll() {
    return List.copyOf(entries.values());
  }
}
