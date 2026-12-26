package com.polspeak.content.lesson.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** The saved versions of lessons. The caller checks who owns the lesson. */
public interface SavedVersionRepository extends JpaRepository<SavedVersion, UUID> {

  /** A version without its content. */
  interface Entry {
    int getNumber();

    boolean getAiDraft();

    String getTitle();

    Instant getCreatedAt();
  }

  @Query(
      """
      select v.number as number, v.aiDraft as aiDraft, v.title as title, v.createdAt as createdAt
      from SavedVersion v where v.lessonId = ?1 order by v.number desc
      """)
  List<Entry> list(UUID lessonId, Limit limit);

  Optional<SavedVersion> findByLessonIdAndNumber(UUID lessonId, int number);

  Optional<SavedVersion> findByLessonIdAndAiDraftTrue(UUID lessonId);

  @Query("select coalesce(max(v.number), 0) from SavedVersion v where v.lessonId = ?1")
  int lastNumber(UUID lessonId);
}
