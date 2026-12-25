package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.Attendee;
import com.polspeak.classroom.schedule.domain.Repeat;
import com.polspeak.classroom.schedule.domain.ScheduledLesson;
import com.polspeak.classroom.schedule.events.ScheduleLessonPayload;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.common.events.EventPublisher;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** Tells the students with a login about a new or cancelled lesson. */
@Component
class LessonAnnouncements {

  private final StudentRepository students;
  private final EventPublisher events;

  LessonAnnouncements(StudentRepository students, EventPublisher events) {
    this.students = students;
    this.events = events;
  }

  void publish(String type, UUID ownerId, ScheduledLesson lesson) {
    Attendee attendee = lesson.attendee();
    var details = lesson.details();
    events.publish(
        type,
        attendee.id(),
        ownerId,
        new ScheduleLessonPayload(
            lesson.getId(),
            ownerId,
            logins(ownerId, attendee),
            details.title(),
            details.date(),
            details.startTime().toString(),
            details.timeZone(),
            details.repeat() == Repeat.WEEKLY));
  }

  private List<UUID> logins(UUID ownerId, Attendee attendee) {
    UUID groupId = attendee.groupId();
    Stream<Student> members =
        groupId != null
            ? students.findByOwnerIdAndGroupId(ownerId, groupId).stream()
            : students.findByIdAndOwnerId(attendee.id(), ownerId).stream();
    return members.map(Student::getUserId).filter(Objects::nonNull).toList();
  }
}
