package io.github.trysac.hex_appointment_scheduling.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** Tests of the value objects and the base error. */
class ValueObjectsTest {

  @Test
  void appointmentIdIsTrimmed() {
    assertEquals("a1", new AppointmentId("  a1 ").value());
    assertEquals("a1", new AppointmentId("a1").toString());
  }

  @Test
  void appointmentIdRejectsNullBlankAndTooLongValues() {
    assertThrows(NullPointerException.class, () -> new AppointmentId(null));
    assertThrows(IllegalArgumentException.class, () -> new AppointmentId("   "));
    assertThrows(IllegalArgumentException.class, () -> new AppointmentId("x".repeat(65)));
    assertEquals(64, new AppointmentId("x".repeat(64)).value().length());
  }

  @Test
  void newIdsAreUnique() {
    assertNotEquals(AppointmentId.newId(), AppointmentId.newId());
  }

  @Test
  void customerNameIsTrimmedAndCappedAt100Characters() {
    assertEquals("Alice", new CustomerName(" Alice ").value());
    assertThrows(NullPointerException.class, () -> new CustomerName(null));
    assertThrows(IllegalArgumentException.class, () -> new CustomerName(" "));
    assertThrows(IllegalArgumentException.class, () -> new CustomerName("x".repeat(101)));
    assertEquals(100, new CustomerName("x".repeat(100)).value().length());
  }

  @Test
  void defaultBufferIsTenMinutes() {
    assertEquals(Duration.ofMinutes(10), BufferPolicy.DEFAULT.buffer());
    assertEquals(BufferPolicy.ofMinutes(10), BufferPolicy.DEFAULT);
    assertEquals(Duration.ZERO, BufferPolicy.ofMinutes(0).buffer());
  }

  @Test
  void bufferPolicyRejectsNullAndNegativeBuffers() {
    assertThrows(NullPointerException.class, () -> new BufferPolicy(null));
    assertThrows(IllegalArgumentException.class, () -> BufferPolicy.ofMinutes(-1));
  }

  @Test
  void domainErrorsCarryStableCodes() {
    assertEquals(
        "LATE_CANCELLATION", new LateCancellationException(Duration.ofMinutes(23)).getCode());
    assertEquals(
        "OVERLAPPING_APPOINTMENT",
        new OverlappingAppointmentException(
                new TimeSlot(
                    LocalDateTime.of(2025, 6, 2, 9, 0), LocalDateTime.of(2025, 6, 2, 9, 30)))
            .getCode());
    assertThrows(NullPointerException.class, () -> new LateCancellationException(null));
    assertThrows(NullPointerException.class, () -> new OverlappingAppointmentException(null));
  }

  private static final class TestError extends SchedulingException {

    private static final long serialVersionUID = 1L;

    TestError(String code) {
      super(code, "test error");
    }
  }

  @Test
  void theBaseErrorValidatesItsCode() {
    assertEquals("TEST", new TestError("TEST").getCode());
    assertThrows(NullPointerException.class, () -> new TestError(null));
    assertThrows(IllegalArgumentException.class, () -> new TestError(" "));
    assertThrows(IllegalArgumentException.class, () -> new TestError("x".repeat(65)));
  }
}
