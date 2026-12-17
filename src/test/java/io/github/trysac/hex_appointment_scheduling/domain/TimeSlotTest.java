package io.github.trysac.hex_appointment_scheduling.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.From;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.junit.jupiter.api.Test;

/** Unit and property tests of the overlap rule. */
class TimeSlotTest {

  private static TimeSlot slot(String start, String end) {
    LocalDate day = LocalDate.of(2025, 6, 2);
    return new TimeSlot(
        LocalDateTime.of(day, LocalTime.parse(start)), LocalDateTime.of(day, LocalTime.parse(end)));
  }

  @Test
  void twoSlotsOverlapWhenTheyShareAtLeastOneMinute() {
    assertTrue(
        slot("09:00", "09:30").overlapsWith(slot("09:29", "10:00"), BufferPolicy.ofMinutes(0)));
    assertFalse(
        slot("09:00", "09:30").overlapsWith(slot("09:30", "10:00"), BufferPolicy.ofMinutes(0)));
  }

  @Test
  void aBufferOfTenMinutesBlocksNineThirtyFiveAndNotNineForty() {
    TimeSlot booked = slot("09:00", "09:30");
    BufferPolicy buffer = BufferPolicy.ofMinutes(10);
    assertTrue(booked.overlapsWith(slot("09:35", "10:00"), buffer));
    assertFalse(booked.overlapsWith(slot("09:40", "10:00"), buffer));
  }

  @Test
  void theBufferAlsoBlocksTheMinuteBeforeItEnds() {
    assertTrue(
        slot("09:00", "09:30").overlapsWith(slot("09:39", "10:00"), BufferPolicy.ofMinutes(10)));
    assertTrue(
        slot("09:00", "09:30").overlapsWith(slot("08:45", "08:51"), BufferPolicy.ofMinutes(10)));
    assertFalse(
        slot("09:00", "09:30").overlapsWith(slot("08:40", "08:50"), BufferPolicy.ofMinutes(10)));
  }

  /** Parses a slot written as {@code HH:mm-HH:mm} on the test day. */
  private static TimeSlot parse(String text) {
    int dash = text.indexOf('-');
    return slot(text.substring(0, dash), text.substring(dash + 1));
  }

  @Test
  void aSlotWrittenAsARangeOverlapsItself() {
    assertTrue(parse("09:00-09:30").overlapsWith(parse("09:00-09:30"), BufferPolicy.ofMinutes(0)));
  }

  @Test
  void identicalSlotsOverlap() {
    assertTrue(
        slot("09:00", "09:30").overlapsWith(slot("09:00", "09:30"), BufferPolicy.ofMinutes(0)));
  }

  @Test
  void rejectsInvalidSlots() {
    LocalDateTime start = LocalDateTime.of(2025, 6, 2, 9, 0);
    assertThrows(NullPointerException.class, () -> new TimeSlot(null, start.plusMinutes(30)));
    assertThrows(NullPointerException.class, () -> new TimeSlot(start, null));
    assertThrows(IllegalArgumentException.class, () -> new TimeSlot(start, start));
    assertThrows(IllegalArgumentException.class, () -> new TimeSlot(start.plusMinutes(30), start));
    assertThrows(IllegalArgumentException.class, () -> new TimeSlot(start, start.plusSeconds(30)));
  }

  @Test
  void rejectsNullArgumentsToTheOverlapCheck() {
    TimeSlot booked = slot("09:00", "09:30");
    assertThrows(NullPointerException.class, () -> booked.overlapsWith(null, BufferPolicy.DEFAULT));
    assertThrows(
        NullPointerException.class, () -> booked.overlapsWith(slot("10:00", "10:30"), null));
  }

  @Test
  void durationIsEndMinusStart() {
    assertEquals(Duration.ofMinutes(30), slot("09:00", "09:30").duration());
    assertEquals(Duration.ofMinutes(1), slot("09:00", "09:01").duration());
  }

  @Property
  void overlapIsSymmetric(
      @ForAll @From("slots") TimeSlot first,
      @ForAll @From("slots") TimeSlot second,
      @ForAll @From("buffers") BufferPolicy buffer) {
    assertEquals(first.overlapsWith(second, buffer), second.overlapsWith(first, buffer));
  }

  @Property
  void overlapIsMonotonicInTheBuffer(
      @ForAll @From("slots") TimeSlot first,
      @ForAll @From("slots") TimeSlot second,
      @ForAll @From("buffers") BufferPolicy small) {
    if (first.overlapsWith(second, small)) {
      BufferPolicy large = new BufferPolicy(small.buffer().plusMinutes(30));
      assertTrue(first.overlapsWith(second, large));
    }
  }

  @Property
  void aSlotAlwaysOverlapsItself(@ForAll @From("slots") TimeSlot candidate) {
    assertTrue(candidate.overlapsWith(candidate, BufferPolicy.ofMinutes(0)));
  }

  /** Provides 30-minute slots anywhere in a 100,000-minute window. */
  @Provide
  Arbitrary<TimeSlot> slots() {
    return Arbitraries.longs()
        .between(0, 100_000)
        .map(
            startMinute -> {
              LocalDateTime start = LocalDateTime.of(2025, 1, 1, 0, 0).plusMinutes(startMinute);
              return new TimeSlot(start, start.plusMinutes(30));
            });
  }

  /** Provides buffers between 0 and 120 minutes. */
  @Provide
  Arbitrary<BufferPolicy> buffers() {
    return Arbitraries.longs().between(0, 120).map(BufferPolicy::ofMinutes);
  }
}
