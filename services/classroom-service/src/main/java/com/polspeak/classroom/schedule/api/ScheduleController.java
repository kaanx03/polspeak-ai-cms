package com.polspeak.classroom.schedule.api;

import com.polspeak.classroom.api.ScheduleApi;
import com.polspeak.classroom.api.model.LessonSourceDto;
import com.polspeak.classroom.api.model.LessonTypeDto;
import com.polspeak.classroom.api.model.NewScheduledLessonDto;
import com.polspeak.classroom.api.model.RepeatDto;
import com.polspeak.classroom.api.model.ScheduledLessonDto;
import com.polspeak.classroom.api.model.ScheduledLessonUpdateDto;
import com.polspeak.classroom.api.model.WeekdayDto;
import com.polspeak.classroom.schedule.application.CalendarLesson;
import com.polspeak.classroom.schedule.application.CreateScheduledLessonUseCase;
import com.polspeak.classroom.schedule.application.DeleteScheduledLessonUseCase;
import com.polspeak.classroom.schedule.application.GetScheduledLessonUseCase;
import com.polspeak.classroom.schedule.application.ListScheduledLessonsUseCase;
import com.polspeak.classroom.schedule.application.UpdateScheduledLessonUseCase;
import com.polspeak.classroom.schedule.domain.Repeat;
import com.polspeak.classroom.student.application.StudentAccess;
import com.polspeak.common.web.CurrentUser;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ScheduleController implements ScheduleApi {

  private final ListScheduledLessonsUseCase list;
  private final GetScheduledLessonUseCase get;
  private final CreateScheduledLessonUseCase create;
  private final UpdateScheduledLessonUseCase update;
  private final DeleteScheduledLessonUseCase delete;

  ScheduleController(
      ListScheduledLessonsUseCase list,
      GetScheduledLessonUseCase get,
      CreateScheduledLessonUseCase create,
      UpdateScheduledLessonUseCase update,
      DeleteScheduledLessonUseCase delete) {
    this.list = list;
    this.get = get;
    this.create = create;
    this.update = update;
    this.delete = delete;
  }

  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<List<ScheduledLessonDto>> listScheduledLessons(
      LocalDate from, LocalDate to, UUID studentId, UUID groupId) {
    CurrentUser user = CurrentUser.get();
    return ResponseEntity.ok(
        list.list(user, from, to, studentId, groupId).stream().map(l -> dto(user, l)).toList());
  }

  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<ScheduledLessonDto> getScheduledLesson(UUID id, LocalDate date) {
    CurrentUser user = CurrentUser.get();
    return ResponseEntity.ok(dto(user, get.get(user, id, date)));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<ScheduledLessonDto> createScheduledLesson(
      NewScheduledLessonDto newScheduledLesson) {
    CurrentUser user = CurrentUser.get();
    var lesson = create.create(user.id(), newScheduledLesson);
    return ResponseEntity.status(HttpStatus.CREATED).body(dto(user, lesson));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<ScheduledLessonDto> updateScheduledLesson(
      UUID id, ScheduledLessonUpdateDto scheduledLessonUpdate) {
    CurrentUser user = CurrentUser.get();
    return ResponseEntity.ok(dto(user, update.update(user.id(), id, scheduledLessonUpdate)));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<Void> deleteScheduledLesson(UUID id) {
    delete.delete(CurrentUser.get().id(), id);
    return ResponseEntity.noContent().build();
  }

  /** A student sees neither the notes of the teacher nor conflicts. */
  private static ScheduledLessonDto dto(CurrentUser user, CalendarLesson lesson) {
    var plan = lesson.plan();
    var times = plan.times();
    boolean student = StudentAccess.isStudent(user);
    var dto =
        new ScheduledLessonDto()
            .id(plan.id())
            .studentId(plan.attendee().studentId())
            .groupId(plan.attendee().groupId())
            .studentName(lesson.studentName())
            .groupName(lesson.groupName())
            .groupColor(lesson.groupColor())
            .title(plan.title())
            .date(lesson.date())
            .startTime(times.start().toString())
            .endTime(times.end().toString())
            .timeZone(times.zone().getId())
            .type(LessonTypeDto.valueOf(plan.type().name()))
            .repeat(RepeatDto.valueOf(plan.repeat().name()))
            .day(WeekdayDto.valueOf(lesson.date().getDayOfWeek().name()))
            .duration(Math.toIntExact(Duration.between(times.start(), times.end()).toMinutes()))
            .source(LessonSourceDto.valueOf(plan.source().name()))
            .completed(lesson.completed())
            .conflicts(student ? List.of() : lesson.conflicts())
            .createdAt(plan.createdAt())
            .updatedAt(plan.updatedAt());
    if (plan.repeat() == Repeat.WEEKLY) {
      dto.repeatUntil(times.until());
    }
    if (!student) {
      dto.notes(plan.notes());
    }
    return dto;
  }
}
