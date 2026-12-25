package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.LessonPlan;
import com.polspeak.classroom.schedule.domain.ScheduledLesson;
import com.polspeak.classroom.schedule.domain.ScheduledLessonRepository;
import com.polspeak.classroom.student.application.StudentAccess;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.common.web.CurrentUser;
import com.polspeak.common.web.ProblemException;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetScheduledLessonUseCase {

  private final ScheduledLessonRepository lessons;
  private final ProfilePlans profiles;
  private final LessonCalendar calendar;
  private final StudentAccess access;

  GetScheduledLessonUseCase(
      ScheduledLessonRepository lessons,
      ProfilePlans profiles,
      LessonCalendar calendar,
      StudentAccess access) {
    this.lessons = lessons;
    this.profiles = profiles;
    this.calendar = calendar;
    this.access = access;
  }

  /** Without a date, the first one of a weekly lesson. */
  @Transactional(readOnly = true)
  public CalendarLesson get(CurrentUser user, UUID lessonId, @Nullable LocalDate date) {
    Student self = StudentAccess.isStudent(user) ? access.ofLogin(user.id()) : null;
    UUID ownerId = self == null ? user.id() : self.getOwnerId();
    LessonPlan plan =
        lessons
            .findByIdAndOwnerId(lessonId, ownerId)
            .map(ScheduledLesson::plan)
            .or(
                () ->
                    profiles.ofTeacher(ownerId).stream()
                        .filter(p -> p.id().equals(lessonId))
                        .findFirst())
            .filter(p -> self == null || ListScheduledLessonsUseCase.attends(self, p.attendee()))
            .orElseThrow(GetScheduledLessonUseCase::notFound);
    LocalDate day = date == null ? plan.times().first() : date;
    return calendar.between(ownerId, day, day).stream()
        .filter(l -> l.plan().id().equals(lessonId))
        .findFirst()
        .orElseThrow(GetScheduledLessonUseCase::notFound);
  }

  private static ProblemException notFound() {
    return new ProblemException(HttpStatus.NOT_FOUND, "This lesson does not exist.");
  }
}
