package com.polspeak.classroom.student.application;

import com.polspeak.classroom.api.model.NewStudentDto;
import com.polspeak.classroom.student.domain.CefrLevel;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.classroom.student.domain.StudentStatus;
import com.polspeak.classroom.student.events.LearnerPayload;
import com.polspeak.common.events.EventPublisher;
import com.polspeak.common.web.ProblemException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateStudentUseCase {

  private static final int MOST_STUDENTS = 500;

  private final StudentRepository students;
  private final GroupChoice groups;
  private final EventPublisher events;
  private final Clock clock;

  CreateStudentUseCase(
      StudentRepository students, GroupChoice groups, EventPublisher events, Clock clock) {
    this.students = students;
    this.groups = groups;
    this.events = events;
    this.clock = clock;
  }

  @Transactional
  public Student create(UUID ownerId, NewStudentDto sent) {
    if (students.countByOwnerId(ownerId) >= MOST_STUDENTS) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "You cannot have more than 500 students.");
    }
    var student =
        new Student(
            UUID.randomUUID(),
            ownerId,
            sent.getName(),
            CefrLevel.valueOf(sent.getLevel().name()),
            clock.instant());
    if (sent.getInitials() != null) {
      student.changeInitials(sent.getInitials());
    }
    if (sent.getColor() != null) {
      student.changeColor(sent.getColor());
    }
    if (sent.getStatus() != null) {
      student.changeStatus(StudentStatus.valueOf(sent.getStatus().name()));
    }
    student.moveToGroup(groups.check(ownerId, sent.getGroupId().orElse(null)));
    student.changeEmail(sent.getEmail().orElse(null));
    student.changePhone(sent.getPhone().orElse(null));
    student.changeParentName(sent.getParentName().orElse(null));
    student.changeParentEmail(sent.getParentEmail().orElse(null));
    student.changeParentPhone(sent.getParentPhone().orElse(null));
    student.changeNotes(sent.getNotes().orElse(null));
    student.changeRecurringSchedule(ScheduleInput.read(sent.getRecurringSchedule().orElse(null)));
    if (sent.getTopicsCovered() != null) {
      student.replaceTopicsCovered(sent.getTopicsCovered());
    }
    if (sent.getCustomTopics() != null) {
      student.replaceCustomTopics(sent.getCustomTopics());
    }
    students.save(student);
    events.publish(
        "learner.created",
        student.getId(),
        ownerId,
        new LearnerPayload(student.getId(), ownerId, null, student.getName()));
    return student;
  }
}
