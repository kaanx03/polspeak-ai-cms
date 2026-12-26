package com.polspeak.content.lesson.application;

import com.polspeak.content.lesson.application.VersionComparison.Field;
import com.polspeak.content.lesson.application.VersionComparison.FieldChange;
import com.polspeak.content.lesson.domain.LessonContent;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.domain.SavedVersion;
import com.polspeak.content.lesson.domain.SavedVersionRepository;
import com.polspeak.content.lesson.domain.comparison.LessonComparison;
import com.polspeak.content.lesson.domain.comparison.TextComparison;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Shows what changed between two versions of a lesson. */
@Service
public class CompareVersionsUseCase {

  private final LessonRepository lessons;
  private final SavedVersionRepository versions;
  private final TopicTitles titles;
  private final int mostChanges;

  CompareVersionsUseCase(
      LessonRepository lessons,
      SavedVersionRepository versions,
      TopicTitles titles,
      @Value("${polspeak.comparison.most-changes}") int mostChanges) {
    this.lessons = lessons;
    this.versions = versions;
    this.titles = titles;
    this.mostChanges = mostChanges;
  }

  @Transactional(readOnly = true)
  public VersionComparison compare(UUID ownerId, UUID lessonId, int from, int to) {
    if (lessons.findByIdAndOwnerId(lessonId, ownerId).isEmpty()) {
      throw LessonProblems.notFound();
    }
    LessonContent before = version(lessonId, from).content();
    LessonContent after = version(lessonId, to).content();
    return new VersionComparison(
        from,
        to,
        fields(ownerId, before, after),
        LessonComparison.of(before.modules(), after.modules(), mostChanges).changes(),
        aiDraftKept(lessonId, after));
  }

  private SavedVersion version(UUID lessonId, int number) {
    return versions
        .findByLessonIdAndNumber(lessonId, number)
        .orElseThrow(LessonProblems::versionNotFound);
  }

  private OptionalDouble aiDraftKept(UUID lessonId, LessonContent content) {
    return versions
        .findByLessonIdAndAiDraftTrue(lessonId)
        .map(draft ->
            LessonComparison.of(draft.content().modules(), content.modules(), mostChanges)
                .keptShare())
        .orElseGet(OptionalDouble::empty);
  }

  private List<FieldChange> fields(UUID ownerId, LessonContent before, LessonContent after) {
    List<FieldChange> changes = new ArrayList<>();
    add(changes, Field.TITLE, before.title(), after.title());
    add(changes, Field.DESCRIPTION, before.description(), after.description());
    add(changes, Field.LEVEL, before.level().name(), after.level().name());
    add(changes, Field.TOPIC, topic(ownerId, before.topicId()), topic(ownerId, after.topicId()));
    return changes;
  }

  /** A topic that was deleted since then has no title any more. */
  private String topic(UUID ownerId, @Nullable UUID topicId) {
    return topicId == null ? "" : titles.find(ownerId, topicId).orElse("");
  }

  private void add(List<FieldChange> changes, Field field, String before, String after) {
    if (!before.equals(after)) {
      changes.add(new FieldChange(field, TextComparison.of(before, after, mostChanges).runs()));
    }
  }
}
