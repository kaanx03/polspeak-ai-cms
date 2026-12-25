package com.polspeak.classroom.schedule.domain;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Who a lesson is for: one student or one group, never both. */
public record Attendee(@Nullable UUID studentId, @Nullable UUID groupId) {

  public Attendee {
    if ((studentId == null) == (groupId == null)) {
      throw new InvalidScheduleException("Choose either a student or a group.");
    }
  }

  /** The id of the student or group. */
  public UUID id() {
    UUID id = studentId != null ? studentId : groupId;
    if (id == null) {
      throw new IllegalStateException("A lesson without a student or group");
    }
    return id;
  }
}
