package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.api.model.NewLessonHistoryEntryDto;
import com.polspeak.classroom.schedule.domain.Attendee;
import com.polspeak.classroom.schedule.domain.LessonHistoryEntry;
import com.polspeak.classroom.schedule.domain.LessonHistoryRepository;
import com.polspeak.classroom.schedule.domain.ScheduledLessonRepository;
import com.polspeak.classroom.student.domain.GroupRepository;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.common.web.ProblemException;
import java.time.Clock;
import java.time.LocalTime;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateLessonHistoryUseCase {

  private final LessonHistoryRepository history;
  private final ScheduledLessonRepository lessons;
  private final ProfilePlans profiles;
  private final StudentRepository students;
  private final GroupRepository groups;
  private final Clock clock;

  CreateLessonHistoryUseCase(
      LessonHistoryRepository history,
      ScheduledLessonRepository lessons,
      ProfilePlans profiles,
      StudentRepository students,
      GroupRepository groups,
      Clock clock) {
    this.history = history;
    this.lessons = lessons;
    this.profiles = profiles;
    this.students = students;
    this.groups = groups;
    this.clock = clock;
  }

  @Transactional
  public LessonHistoryEntry create(UUID ownerId, NewLessonHistoryEntryDto sent) {
    var attendee =
        new Attendee(sent.getStudentId().orElse(null), sent.getGroupId().orElse(null));
    boolean known =
        attendee.studentId() != null
            ? students.findByIdAndOwnerId(attendee.id(), ownerId).isPresent()
            : groups.findByIdAndOwnerId(attendee.id(), ownerId).isPresent();
    if (!known) {
      throw unprocessable("This student or group does not exist.");
    }
    UUID lessonId = sent.getLessonId().orElse(null);
    if (lessonId != null) {
      requireLesson(ownerId, lessonId, attendee);
      if (history.existsByLessonIdAndDate(lessonId, sent.getDate())) {
        throw alreadyRecorded();
      }
    }
    var entry =
        new LessonHistoryEntry(
            UUID.randomUUID(),
            ownerId,
            attendee,
            lessonId,
            new LessonHistoryEntry.Held(
                sent.getDate(),
                sent.getTopic(),
                time(sent.getStartTime().orElse(null)),
                time(sent.getEndTime().orElse(null)),
                sent.getDuration(),
                sent.getNotes().orElse(null)),
            clock.instant());
    try {
      return history.saveAndFlush(entry);
    } catch (DataIntegrityViolationException e) {
      throw alreadyRecorded(); // the same request twice at the same moment
    }
  }

  private void requireLesson(UUID ownerId, UUID lessonId, Attendee attendee) {
    boolean matches =
        lessons
            .findByIdAndOwnerId(lessonId, ownerId)
            .map(l -> l.attendee().equals(attendee))
            .orElseGet(
                () ->
                    profiles.ofTeacher(ownerId).stream()
                        .anyMatch(p -> p.id().equals(lessonId) && p.attendee().equals(attendee)));
    if (!matches) {
      throw unprocessable("This scheduled lesson does not exist for this student or group.");
    }
  }

  private static @Nullable LocalTime time(@Nullable String text) {
    return text == null ? null : LocalTime.parse(text);
  }

  private static ProblemException unprocessable(String detail) {
    return new ProblemException(HttpStatus.UNPROCESSABLE_CONTENT, detail);
  }

  private static ProblemException alreadyRecorded() {
    return new ProblemException(
        HttpStatus.CONFLICT, "This lesson is already recorded for this date.");
  }
}
