package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.api.model.NewScheduledLessonDto;
import com.polspeak.classroom.schedule.domain.Attendee;
import com.polspeak.classroom.schedule.domain.LessonType;
import com.polspeak.classroom.schedule.domain.Repeat;
import com.polspeak.classroom.schedule.domain.ScheduledLesson;
import com.polspeak.classroom.schedule.domain.ScheduledLessonRepository;
import com.polspeak.classroom.student.domain.GroupRepository;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.common.web.ProblemException;
import java.time.Clock;
import java.time.LocalTime;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateScheduledLessonUseCase {

  private final ScheduledLessonRepository lessons;
  private final StudentRepository students;
  private final GroupRepository groups;
  private final LessonCalendar calendar;
  private final LessonAnnouncements announcements;
  private final Clock clock;

  CreateScheduledLessonUseCase(
      ScheduledLessonRepository lessons,
      StudentRepository students,
      GroupRepository groups,
      LessonCalendar calendar,
      LessonAnnouncements announcements,
      Clock clock) {
    this.lessons = lessons;
    this.students = students;
    this.groups = groups;
    this.calendar = calendar;
    this.announcements = announcements;
    this.clock = clock;
  }

  @Transactional
  public CalendarLesson create(UUID ownerId, NewScheduledLessonDto sent) {
    var attendee =
        new Attendee(sent.getStudentId().orElse(null), sent.getGroupId().orElse(null));
    requireOwn(ownerId, attendee);
    var lesson = new ScheduledLesson(UUID.randomUUID(), ownerId, attendee, clock.instant());
    lesson.describe(
        new ScheduledLesson.Details(
            sent.getTitle(),
            sent.getNotes().orElse(null),
            sent.getDate(),
            LocalTime.parse(sent.getStartTime()),
            LocalTime.parse(sent.getEndTime()),
            sent.getTimeZone(),
            sent.getType() == null
                ? LessonType.REGULAR
                : LessonType.valueOf(sent.getType().name()),
            sent.getRepeat() == null ? Repeat.NONE : Repeat.valueOf(sent.getRepeat().name()),
            sent.getRepeatUntil().orElse(null)),
        clock.instant());
    lessons.saveAndFlush(lesson);
    announcements.publish("schedule.lesson-created", ownerId, lesson);
    return calendar.between(ownerId, sent.getDate(), sent.getDate()).stream()
        .filter(l -> l.plan().id().equals(lesson.getId()))
        .findFirst()
        .orElseThrow();
  }

  private void requireOwn(UUID ownerId, Attendee attendee) {
    boolean found =
        attendee.studentId() != null
            ? students.findByIdAndOwnerId(attendee.id(), ownerId).isPresent()
            : groups.findByIdAndOwnerId(attendee.id(), ownerId).isPresent();
    if (!found) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "This student or group does not exist.");
    }
  }
}
