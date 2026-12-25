package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.Group;
import com.polspeak.classroom.student.domain.GroupRepository;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListGroupsUseCase {

  private final GroupRepository groups;

  ListGroupsUseCase(GroupRepository groups) {
    this.groups = groups;
  }

  @Transactional(readOnly = true)
  public List<Group> list(UUID ownerId) {
    return groups.findByOwnerId(ownerId).stream()
        .sorted(
            Comparator.comparing(Group::getName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Group::getId))
        .toList();
  }
}
