package com.polspeak.content.lesson.application;

import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import com.polspeak.content.lesson.domain.Lesson;
import com.polspeak.content.lesson.domain.LessonContent;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.domain.SavedVersion;
import com.polspeak.content.lesson.domain.SavedVersionRepository;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates a draft lesson. */
@Service
public class CreateLessonUseCase {

  private final LessonRepository lessons;
  private final SavedVersionRepository versions;
  private final CurriculumTopicRepository topics;
  private final TopicTitles titles;
  private final LessonAnnouncements announcements;
  private final Clock clock;

  CreateLessonUseCase(
      LessonRepository lessons,
      SavedVersionRepository versions,
      CurriculumTopicRepository topics,
      TopicTitles titles,
      LessonAnnouncements announcements,
      Clock clock) {
    this.lessons = lessons;
    this.versions = versions;
    this.topics = topics;
    this.titles = titles;
    this.announcements = announcements;
    this.clock = clock;
  }

  @Transactional
  public LessonDetails create(UUID ownerId, LessonContent content) {
    var topicId = content.topicId();
    if (topicId != null && !topics.existsByIdAndOwnerId(topicId, ownerId)) {
      throw LessonProblems.unknownTopic();
    }
    var lesson =
        Lesson.draft(
            ownerId,
            content,
            lessons.lastPosition(ownerId, content.level()) + 1,
            clock.instant().truncatedTo(ChronoUnit.MICROS));
    lessons.saveAndFlush(lesson);
    versions.save(SavedVersion.first(lesson));
    announcements.created(lesson);
    return titles.describe(LessonSnapshot.of(lesson));
  }
}
