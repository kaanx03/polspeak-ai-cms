package com.polspeak.content.lesson.domain;

import com.polspeak.content.curriculum.domain.CefrLevel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Lessons. Teachers reach them only together with their own id. */
public interface LessonRepository
    extends JpaRepository<Lesson, UUID>, JpaSpecificationExecutor<Lesson> {

  Optional<Lesson> findByIdAndOwnerId(UUID id, UUID ownerId);

  boolean existsByIdAndStatus(UUID id, LessonStatus status);

  boolean existsBySourceJobId(UUID sourceJobId);

  @Query("select coalesce(max(l.position), -1) from Lesson l where l.ownerId = ?1 and l.level = ?2")
  int lastPosition(UUID ownerId, CefrLevel level);

  @Query("select l.id from Lesson l where l.topicId = ?1")
  List<UUID> idsOfTopic(UUID topicId);

  /** Bulk changes leave the version as it is. */
  @Modifying
  @Query("update Lesson l set l.topicId = null where l.topicId = ?1")
  void unlinkTopic(UUID topicId);

  @Modifying
  @Query("update Lesson l set l.position = ?3 where l.id = ?1 and l.ownerId = ?2")
  int move(UUID id, UUID ownerId, int position);
}
