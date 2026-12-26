package com.polspeak.content.lesson.application;

import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import com.polspeak.content.lesson.domain.LessonContent;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.domain.SavedVersion;
import com.polspeak.content.lesson.domain.SavedVersionRepository;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves changes to a lesson, unless it was changed in the meantime. */
@Service
public class UpdateLessonUseCase {

  private final LessonRepository lessons;
  private final SavedVersionRepository versions;
  private final CurriculumTopicRepository topics;
  private final LessonAnnouncements announcements;
  private final ApplicationEventPublisher changes;
  private final TopicTitles titles;
  private final Clock clock;

  UpdateLessonUseCase(
      LessonRepository lessons,
      SavedVersionRepository versions,
      CurriculumTopicRepository topics,
      LessonAnnouncements announcements,
      ApplicationEventPublisher changes,
      TopicTitles titles,
      Clock clock) {
    this.lessons = lessons;
    this.versions = versions;
    this.topics = topics;
    this.announcements = announcements;
    this.changes = changes;
    this.titles = titles;
    this.clock = clock;
  }

  @Transactional
  public LessonDetails update(UUID ownerId, UUID id, LessonEdit edit) {
    var lesson = lessons.findByIdAndOwnerId(id, ownerId).orElseThrow(LessonProblems::notFound);
    lesson.requireVersion(edit.version());
    var current = lesson.content();
    var topicId = edit.topicSent() ? edit.topicId() : current.topicId();
    if (topicId != null && !topics.existsByIdAndOwnerId(topicId, ownerId)) {
      throw LessonProblems.unknownTopic();
    }
    lesson.change(
        new LessonContent(
            Objects.requireNonNullElse(edit.level(), current.level()),
            Objects.requireNonNullElse(edit.title(), current.title()),
            Objects.requireNonNullElse(edit.description(), current.description()),
            topicId,
            Objects.requireNonNullElse(edit.modules(), current.modules())),
        clock.instant().truncatedTo(ChronoUnit.MICROS));
    lessons.flush(); // raises the version before it is read
    if (!lesson.content().equals(current)) {
      versions.save(SavedVersion.next(lesson, versions.lastNumber(id) + 1));
    }
    announcements.updated(lesson);
    changes.publishEvent(new LessonChanged(id));
    return titles.describe(LessonSnapshot.of(lesson));
  }
}
