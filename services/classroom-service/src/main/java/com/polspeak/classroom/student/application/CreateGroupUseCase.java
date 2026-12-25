package com.polspeak.classroom.student.application;

import com.polspeak.classroom.api.model.NewGroupDto;
import com.polspeak.classroom.student.domain.CefrLevel;
import com.polspeak.classroom.student.domain.Group;
import com.polspeak.classroom.student.domain.GroupRepository;
import com.polspeak.common.web.ProblemException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateGroupUseCase {

  private static final int MOST_GROUPS = 200;

  private final GroupRepository groups;
  private final Clock clock;

  CreateGroupUseCase(GroupRepository groups, Clock clock) {
    this.groups = groups;
    this.clock = clock;
  }

  @Transactional
  public Group create(UUID ownerId, NewGroupDto sent) {
    if (groups.countByOwnerId(ownerId) >= MOST_GROUPS) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "You cannot have more than 200 groups.");
    }
    var group =
        new Group(
            UUID.randomUUID(),
            ownerId,
            sent.getName(),
            CefrLevel.valueOf(sent.getLevel().name()),
            clock.instant());
    if (sent.getColor() != null) {
      group.changeColor(sent.getColor());
    }
    group.changeDescription(sent.getDescription().orElse(null));
    group.changeNotes(sent.getNotes().orElse(null));
    group.changeRecurringSchedule(ScheduleInput.read(sent.getRecurringSchedule().orElse(null)));
    return groups.save(group);
  }
}
