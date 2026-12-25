package com.polspeak.classroom.schedule.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class AttendeeTest {

  @Test
  void aLessonIsNotForAStudentAndAGroup() {
    assertThatThrownBy(() -> new Attendee(UUID.randomUUID(), UUID.randomUUID()))
        .isInstanceOf(InvalidScheduleException.class);
  }

  @Test
  void aLessonIsForSomeone() {
    assertThatThrownBy(() -> new Attendee(null, null))
        .isInstanceOf(InvalidScheduleException.class);
  }
}
