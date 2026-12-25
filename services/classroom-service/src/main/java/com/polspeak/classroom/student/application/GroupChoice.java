package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.GroupRepository;
import com.polspeak.common.web.ProblemException;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Checks that a chosen group belongs to the teacher. */
@Component
class GroupChoice {

  private final GroupRepository groups;

  GroupChoice(GroupRepository groups) {
    this.groups = groups;
  }

  @Nullable UUID check(UUID ownerId, @Nullable UUID groupId) {
    if (groupId != null && groups.findByIdAndOwnerId(groupId, ownerId).isEmpty()) {
      throw new ProblemException(HttpStatus.UNPROCESSABLE_CONTENT, "This group does not exist.");
    }
    return groupId;
  }
}
