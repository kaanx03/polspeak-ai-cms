package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.LessonHistoryRepository;
import com.polspeak.classroom.schedule.domain.ScheduledLessonRepository;
import com.polspeak.classroom.student.domain.Group;
import com.polspeak.classroom.student.domain.GroupData;
import com.polspeak.classroom.student.domain.StudentData;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class ScheduleEraser implements StudentData, GroupData {

  private final ScheduledLessonRepository lessons;
  private final LessonHistoryRepository history;
  private final LessonAnnouncements announcements;

  ScheduleEraser(
      ScheduledLessonRepository lessons,
      LessonHistoryRepository history,
      LessonAnnouncements announcements) {
    this.lessons = lessons;
    this.history = history;
    this.announcements = announcements;
  }

  @Override
  public void eraseStudent(UUID studentId) {
    history.deleteAll(history.findByStudentId(studentId));
    lessons.deleteAll(lessons.findByStudentId(studentId));
  }

  @Override
  public void eraseGroup(Group group) {
    history.deleteAll(history.findByGroupId(group.getId()));
    var planned = lessons.findByGroupId(group.getId());
    planned.forEach(
        lesson ->
            announcements.publish("schedule.lesson-cancelled", group.getOwnerId(), lesson));
    lessons.deleteAll(planned);
  }
}
