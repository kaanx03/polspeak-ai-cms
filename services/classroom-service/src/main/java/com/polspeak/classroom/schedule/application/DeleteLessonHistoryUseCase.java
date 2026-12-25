package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.LessonHistoryRepository;
import com.polspeak.classroom.schedule.domain.ScheduledLessonRepository;
import com.polspeak.common.web.ProblemException;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteLessonHistoryUseCase {

  private final LessonHistoryRepository history;
  private final ScheduledLessonRepository lessons;
  private final ProfilePlans profiles;

  DeleteLessonHistoryUseCase(
      LessonHistoryRepository history,
      ScheduledLessonRepository lessons,
      ProfilePlans profiles) {
    this.history = history;
    this.lessons = lessons;
    this.profiles = profiles;
  }

  @Transactional
  public void delete(UUID ownerId, UUID lessonId, @Nullable LocalDate date) {
    var entries = history.findByOwnerIdAndLessonId(ownerId, lessonId);
    if (entries.isEmpty()
        && lessons.findByIdAndOwnerId(lessonId, ownerId).isEmpty()
        && profiles.ofTeacher(ownerId).stream().noneMatch(p -> p.id().equals(lessonId))) {
      throw new ProblemException(HttpStatus.NOT_FOUND, "This lesson does not exist.");
    }
    history.deleteAll(
        entries.stream().filter(e -> date == null || date.equals(e.getDate())).toList());
  }
}
