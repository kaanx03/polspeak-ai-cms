package com.polspeak.content.access.domain;

import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Who may open which lesson. */
public interface LessonAccessRepository extends JpaRepository<LessonAccess, LessonAccessId> {

  @Query("select count(a) > 0 from LessonAccess a where a.userId = ?1 and a.id.lessonId = ?2")
  boolean isAssigned(UUID userId, UUID lessonId);

  @Modifying
  @Query("update LessonAccess a set a.userId = ?2 where a.id.learnerId = ?1")
  void changeAccount(UUID learnerId, @Nullable UUID userId);

  @Modifying
  @Query("delete from LessonAccess a where a.id.learnerId = ?1")
  void removeLearner(UUID learnerId);

  @Modifying
  @Query("delete from LessonAccess a where a.id.lessonId = ?1")
  void removeLesson(UUID lessonId);
}
