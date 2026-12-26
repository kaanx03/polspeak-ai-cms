package com.polspeak.content.lesson.application;

import com.polspeak.content.access.domain.LessonAccessRepository;
import com.polspeak.content.lesson.domain.LessonRepository;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Takes a lesson out of use. It is kept, but the lists, the search and the students lose it. */
@Service
public class ArchiveLessonUseCase {

  private final LessonRepository lessons;
  private final LessonAccessRepository access;
  private final LessonAnnouncements announcements;
  private final ApplicationEventPublisher changes;
  private final TopicTitles titles;
  private final Clock clock;

  ArchiveLessonUseCase(
      LessonRepository lessons,
      LessonAccessRepository access,
      LessonAnnouncements announcements,
      ApplicationEventPublisher changes,
      TopicTitles titles,
      Clock clock) {
    this.lessons = lessons;
    this.access = access;
    this.announcements = announcements;
    this.changes = changes;
    this.titles = titles;
    this.clock = clock;
  }

  @Transactional
  public LessonDetails archive(UUID ownerId, UUID id, int version) {
    var lesson = lessons.findByIdAndOwnerId(id, ownerId).orElseThrow(LessonProblems::notFound);
    lesson.requireVersion(version);
    lesson.archive(clock.instant().truncatedTo(ChronoUnit.MICROS));
    lessons.flush(); // raises the version before it is read
    access.removeLesson(id);
    announcements.archived(lesson);
    changes.publishEvent(new LessonChanged(id));
    return titles.describe(LessonSnapshot.of(lesson));
  }
}
