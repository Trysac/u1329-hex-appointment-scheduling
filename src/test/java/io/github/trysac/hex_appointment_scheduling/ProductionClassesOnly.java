package io.github.trysac.hex_appointment_scheduling;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;

/**
 * Import option that keeps only production classes.
 *
 * <p>Test classes (including nested hand-written fakes) live in the same packages as the production
 * classes, so the layer rules must not analyse them: their names carry {@code Test}, either as the
 * top-level class or as the enclosing class of a nested fake.
 */
public final class ProductionClassesOnly implements ImportOption {

  /** Creates the import option. */
  public ProductionClassesOnly() {}

  /**
   * Includes only locations that are not test classes.
   *
   * @param location the candidate class location
   * @return true when the location is a production class
   */
  @Override
  public boolean includes(Location location) {
    return !location.contains("test-classes") && !location.contains("Test");
  }
}
