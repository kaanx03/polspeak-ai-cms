package com.polspeak.classroom.student.application;

import com.polspeak.classroom.api.model.GroupUpdateDto;
import com.polspeak.classroom.student.domain.CefrLevel;
import com.polspeak.classroom.student.domain.Group;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateGroupUseCase {

  private final StudentAccess access;
  private final Clock clock;

  UpdateGroupUseCase(StudentAccess access, Clock clock) {
    this.access = access;
    this.clock = clock;
  }

  @Transactional
  public Group update(UUID ownerId, UUID groupId, GroupUpdateDto sent) {
    Group group = access.groupOfTeacher(ownerId, groupId);
    if (sent.getName() != null) {
      group.rename(sent.getName());
    }
    if (sent.getLevel() != null) {
      group.changeLevel(CefrLevel.valueOf(sent.getLevel().name()));
    }
    if (sent.getColor() != null) {
      group.changeColor(sent.getColor());
    }
    sent.getDescription().ifPresent(group::changeDescription);
    sent.getNotes().ifPresent(group::changeNotes);
    sent.getRecurringSchedule()
        .ifPresent(time -> group.changeRecurringSchedule(ScheduleInput.read(time)));
    group.touch(clock.instant());
    return group;
  }
}
