package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.Group;
import com.polspeak.classroom.student.domain.GroupData;
import com.polspeak.classroom.student.domain.GroupRepository;
import com.polspeak.classroom.student.domain.StudentRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The members of a deleted group stay as individual students. */
@Service
public class DeleteGroupUseCase {

  private final StudentAccess access;
  private final GroupRepository groups;
  private final StudentRepository students;
  private final List<GroupData> data;
  private final Clock clock;

  DeleteGroupUseCase(
      StudentAccess access,
      GroupRepository groups,
      StudentRepository students,
      List<GroupData> data,
      Clock clock) {
    this.access = access;
    this.groups = groups;
    this.students = students;
    this.data = data;
    this.clock = clock;
  }

  @Transactional
  public void delete(UUID ownerId, UUID groupId) {
    Group group = access.groupOfTeacher(ownerId, groupId);
    data.forEach(area -> area.eraseGroup(group));
    students
        .findByOwnerIdAndGroupId(ownerId, groupId)
        .forEach(
            member -> {
              member.moveToGroup(null);
              member.touch(clock.instant());
            });
    groups.delete(group);
  }
}
