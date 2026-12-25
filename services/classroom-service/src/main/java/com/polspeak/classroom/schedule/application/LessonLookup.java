package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.ScheduledLesson;
import com.polspeak.classroom.schedule.domain.ScheduledLessonRepository;
import com.polspeak.common.web.ProblemException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Finds a lesson that may be changed: one that was entered by hand. */
@Component
class LessonLookup {

  private final ScheduledLessonRepository lessons;
  private final ProfilePlans profiles;

  LessonLookup(ScheduledLessonRepository lessons, ProfilePlans profiles) {
    this.lessons = lessons;
    this.profiles = profiles;
  }

  ScheduledLesson changeable(UUID ownerId, UUID lessonId) {
    return lessons
        .findByIdAndOwnerId(lessonId, ownerId)
        .orElseThrow(
            () ->
                profiles.ofTeacher(ownerId).stream().anyMatch(p -> p.id().equals(lessonId))
                    ? new ProblemException(
                        HttpStatus.CONFLICT,
                        "Change the weekly time of the student or group instead.")
                    : new ProblemException(HttpStatus.NOT_FOUND, "This lesson does not exist."));
  }
}
