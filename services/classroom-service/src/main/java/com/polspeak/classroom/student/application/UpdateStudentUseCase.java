package com.polspeak.classroom.student.application;

import com.polspeak.classroom.api.model.StudentUpdateDto;
import com.polspeak.classroom.student.domain.CefrLevel;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentStatus;
import com.polspeak.classroom.student.events.LearnerPayload;
import com.polspeak.common.events.EventPublisher;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateStudentUseCase {

  private final StudentAccess access;
  private final GroupChoice groups;
  private final EventPublisher events;
  private final Clock clock;

  UpdateStudentUseCase(
      StudentAccess access, GroupChoice groups, EventPublisher events, Clock clock) {
    this.access = access;
    this.groups = groups;
    this.events = events;
    this.clock = clock;
  }

  @Transactional
  public Student update(UUID ownerId, UUID studentId, StudentUpdateDto sent) {
    Student student = access.ofTeacher(ownerId, studentId);
    String nameBefore = student.getName();
    if (sent.getName() != null) {
      student.rename(sent.getName());
    }
    if (sent.getInitials() != null) {
      student.changeInitials(sent.getInitials());
    }
    if (sent.getColor() != null) {
      student.changeColor(sent.getColor());
    }
    if (sent.getLevel() != null) {
      student.changeLevel(CefrLevel.valueOf(sent.getLevel().name()));
    }
    if (sent.getStatus() != null) {
      student.changeStatus(StudentStatus.valueOf(sent.getStatus().name()));
    }
    sent.getGroupId().ifPresent(group -> student.moveToGroup(groups.check(ownerId, group)));
    sent.getEmail().ifPresent(student::changeEmail);
    sent.getPhone().ifPresent(student::changePhone);
    sent.getParentName().ifPresent(student::changeParentName);
    sent.getParentEmail().ifPresent(student::changeParentEmail);
    sent.getParentPhone().ifPresent(student::changeParentPhone);
    sent.getNotes().ifPresent(student::changeNotes);
    sent.getRecurringSchedule()
        .ifPresent(time -> student.changeRecurringSchedule(ScheduleInput.read(time)));
    if (sent.getTopicsCovered() != null) {
      student.replaceTopicsCovered(sent.getTopicsCovered());
    }
    if (sent.getCustomTopics() != null) {
      student.replaceCustomTopics(sent.getCustomTopics());
    }
    student.touch(clock.instant());
    if (!student.getName().equals(nameBefore)) {
      events.publish(
          "learner.updated",
          studentId,
          ownerId,
          new LearnerPayload(studentId, ownerId, student.getUserId(), student.getName()));
    }
    return student;
  }
}
