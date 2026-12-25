package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.Attendee;
import com.polspeak.classroom.student.application.StudentAccess;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.common.web.CurrentUser;
import com.polspeak.common.web.ProblemException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListScheduledLessonsUseCase {

  private static final int MOST_DAYS = 366;
  private static final int MOST_LESSONS = 2000;

  private final LessonCalendar calendar;
  private final StudentAccess access;

  ListScheduledLessonsUseCase(LessonCalendar calendar, StudentAccess access) {
    this.calendar = calendar;
    this.access = access;
  }

  @Transactional(readOnly = true)
  public List<CalendarLesson> list(
      CurrentUser user,
      LocalDate from,
      LocalDate to,
      @Nullable UUID studentId,
      @Nullable UUID groupId) {
    if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > MOST_DAYS) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "Choose a range of at most 366 days.");
    }
    Student self = StudentAccess.isStudent(user) ? access.ofLogin(user.id()) : null;
    check(user, self, studentId, groupId);
    UUID ownerId = self == null ? user.id() : self.getOwnerId();
    return calendar.between(ownerId, from, to).stream()
        .filter(l -> self == null || attends(self, l.plan().attendee()))
        .filter(l -> studentId == null || studentId.equals(l.plan().attendee().studentId()))
        .filter(l -> groupId == null || groupId.equals(l.plan().attendee().groupId()))
        .limit(MOST_LESSONS)
        .toList();
  }

  private void check(
      CurrentUser user,
      @Nullable Student self,
      @Nullable UUID studentId,
      @Nullable UUID groupId) {
    if (self == null) {
      if (studentId != null) {
        access.ofTeacher(user.id(), studentId);
      }
      if (groupId != null) {
        access.groupOfTeacher(user.id(), groupId);
      }
    } else if ((studentId != null && !studentId.equals(self.getId()))
        || (groupId != null && !groupId.equals(self.getGroupId()))) {
      throw new ProblemException(HttpStatus.NOT_FOUND, "This schedule does not exist.");
    }
  }

  static boolean attends(Student student, Attendee attendee) {
    return student.getId().equals(attendee.studentId())
        || (attendee.groupId() != null
            && Objects.equals(attendee.groupId(), student.getGroupId()));
  }
}
