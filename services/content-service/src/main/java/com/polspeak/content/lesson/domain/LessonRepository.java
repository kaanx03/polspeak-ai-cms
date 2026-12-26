package com.polspeak.content.lesson.domain;

import com.polspeak.content.curriculum.domain.CefrLevel;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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

  @Query(
      "select distinct l.topicId from Lesson l"
          + " where l.ownerId = ?1 and l.topicId is not null and l.status <> 'ARCHIVED'")
  Set<UUID> topicsWithLesson(UUID ownerId);

  /** Bulk changes leave the version as it is. */
  @Modifying
  @Query("update Lesson l set l.topicId = null where l.topicId = ?1")
  void unlinkTopic(UUID topicId);

  @Modifying
  @Query("update Lesson l set l.position = ?3 where l.id = ?1 and l.ownerId = ?2")
  int move(UUID id, UUID ownerId, int position);

  /** Enough to see whether a lesson changed. */
  interface LessonVersion {
    UUID getId();

    int getVersion();
  }

  /** All lessons that can be found; archived ones cannot. */
  @Query("select l.id as id, l.version as version from Lesson l where l.status <> 'ARCHIVED'")
  List<LessonVersion> versions();

  /** Enough to name a lesson. */
  interface LessonReference {
    UUID getId();

    String getTitle();

    String getLevel();
  }

  /** The lessons of a teacher that contain the address of a file. */
  @Query(
      nativeQuery = true,
      value =
          """
          select l.id, l.title, l.level from lessons l
          where l.owner_id = ?1 and strpos(cast(l.modules as text), ?2) > 0
          order by l.title limit 100
          """)
  List<LessonReference> usingFile(UUID ownerId, String address);

  /** Whether a published lesson assigned to the student contains the address of a file. */
  @Query(
      nativeQuery = true,
      value =
          """
          select exists (
            select 1 from lessons l join lesson_access a on a.lesson_id = l.id
            where a.user_id = ?1 and l.owner_id = ?2 and l.status = 'PUBLISHED'
              and strpos(cast(l.modules as text), ?3) > 0)
          """)
  boolean studentSees(UUID userId, UUID ownerId, String address);
}
