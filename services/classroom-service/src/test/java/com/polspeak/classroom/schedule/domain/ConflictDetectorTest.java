package com.polspeak.classroom.schedule.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConflictDetectorTest {

  private static ConflictDetector.Span<String> span(String name, String from, String to) {
    return new ConflictDetector.Span<>(name, at(from), at(to));
  }

  private static Instant at(String time) {
    return Instant.parse("2027-01-04T" + time + ":00Z");
  }

  private static ConflictDetector.Conflict<String> pair(String first, String second) {
    return new ConflictDetector.Conflict<>(first, second);
  }

  @Test
  void findsTheConflictsOfTheExample() {
    var conflicts =
        ConflictDetector.find(
            List.of(
                span("A", "16:00", "17:00"),
                span("B", "16:30", "17:30"),
                span("C", "17:00", "18:00"),
                span("D", "18:00", "19:00")));

    assertThat(conflicts).containsExactlyInAnyOrder(pair("A", "B"), pair("B", "C"));
  }

  @Test
  void lessonsThatOnlyTouchDoNotConflict() {
    var conflicts =
        ConflictDetector.find(
            List.of(span("late", "18:00", "19:00"), span("early", "17:00", "18:00")));

    assertThat(conflicts).isEmpty();
  }

  @Test
  void aNewStartConflictsWithEveryOpenLesson() {
    var conflicts =
        ConflictDetector.find(
            List.of(
                span("A", "10:00", "14:00"),
                span("B", "11:00", "14:00"),
                span("C", "12:00", "13:00")));

    assertThat(conflicts)
        .containsExactlyInAnyOrder(pair("A", "B"), pair("A", "C"), pair("B", "C"));
  }

  @Test
  void equalLessonsConflictWithEachOther() {
    var conflicts =
        ConflictDetector.find(
            List.of(span("A", "10:00", "11:00"), span("A", "10:00", "11:00")));

    assertThat(conflicts).containsExactly(pair("A", "A"));
  }

  @Test
  void aSpanHasToEndAfterItStarts() {
    assertThatThrownBy(() -> span("A", "10:00", "10:00"))
        .isInstanceOf(InvalidScheduleException.class);
  }
}
