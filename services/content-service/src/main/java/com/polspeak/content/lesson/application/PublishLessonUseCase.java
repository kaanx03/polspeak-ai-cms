package com.polspeak.content.lesson.application;

import com.polspeak.content.lesson.domain.LessonRepository;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Publishes a complete draft. */
@Service
public class PublishLessonUseCase {

  private final LessonRepository lessons;
  private final LessonAnnouncements announcements;
  private final ApplicationEventPublisher changes;
  private final TopicTitles titles;
  private final Clock clock;

  PublishLessonUseCase(
      LessonRepository lessons,
      LessonAnnouncements announcements,
      ApplicationEventPublisher changes,
      TopicTitles titles,
      Clock clock) {
    this.lessons = lessons;
    this.announcements = announcements;
    this.changes = changes;
    this.titles = titles;
    this.clock = clock;
  }

  @Transactional
  public LessonDetails publish(UUID ownerId, UUID id, int version) {
    var lesson = lessons.findByIdAndOwnerId(id, ownerId).orElseThrow(LessonProblems::notFound);
    lesson.requireVersion(version);
    lesson.publish(clock.instant().truncatedTo(ChronoUnit.MICROS));
    lessons.flush(); // raises the version before it is read
    announcements.published(lesson);
    changes.publishEvent(new LessonChanged(id));
    return titles.describe(LessonSnapshot.of(lesson));
  }
}
