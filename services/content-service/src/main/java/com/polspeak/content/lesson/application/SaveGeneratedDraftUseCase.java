package com.polspeak.content.lesson.application;

import com.polspeak.common.events.EventPublisher;
import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import com.polspeak.content.lesson.domain.Lesson;
import com.polspeak.content.lesson.domain.LessonContent;
import com.polspeak.content.lesson.domain.LessonContentException;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.domain.SavedVersion;
import com.polspeak.content.lesson.domain.SavedVersionRepository;
import com.polspeak.content.lesson.events.DraftCreatedEvent;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves what the AI wrote as a draft, once for each generation job. */
@Service
public class SaveGeneratedDraftUseCase {

  private final LessonRepository lessons;
  private final SavedVersionRepository versions;
  private final CurriculumTopicRepository topics;
  private final EventPublisher events;
  private final Clock clock;

  SaveGeneratedDraftUseCase(
      LessonRepository lessons,
      SavedVersionRepository versions,
      CurriculumTopicRepository topics,
      EventPublisher events,
      Clock clock) {
    this.lessons = lessons;
    this.versions = versions;
    this.topics = topics;
    this.events = events;
    this.clock = clock;
  }

  /** Refused content is thrown before anything is written, so the caller may carry on. */
  @Transactional(noRollbackFor = LessonContentException.class)
  public void save(UUID ownerId, UUID jobId, LessonContent content) {
    if (lessons.existsBySourceJobId(jobId)) {
      return;
    }
    var topicId = content.topicId();
    // The topic can be deleted while the AI is writing; the draft is still wanted.
    var kept =
        topicId != null && topics.existsByIdAndOwnerId(topicId, ownerId)
            ? content
            : new LessonContent(
                content.level(), content.title(), content.description(), null, content.modules());
    var lesson =
        Lesson.aiDraft(
            ownerId,
            kept,
            jobId,
            lessons.lastPosition(ownerId, kept.level()) + 1,
            clock.instant().truncatedTo(ChronoUnit.MICROS));
    lessons.save(lesson);
    versions.save(SavedVersion.first(lesson));
    events.publish(
        "lesson.draft-created",
        lesson.id(),
        ownerId,
        new DraftCreatedEvent(lesson.id(), ownerId, lesson.title(), lesson.level().name(), jobId));
  }
}
