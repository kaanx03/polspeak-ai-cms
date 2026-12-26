package com.polspeak.content.curriculum.domain;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Topics, always looked up together with their owner. */
public interface CurriculumTopicRepository extends JpaRepository<CurriculumTopic, UUID> {

  Optional<CurriculumTopic> findByIdAndOwnerId(UUID id, UUID ownerId);

  boolean existsByIdAndOwnerId(UUID id, UUID ownerId);

  boolean existsByOwnerId(UUID ownerId);

  List<CurriculumTopic> findByOwnerIdOrderByLevelAscPositionAscTitleAsc(UUID ownerId);

  /** All topics of an owner. Others who want to change them this way wait. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select t from CurriculumTopic t where t.ownerId = ?1 order by t.id")
  List<CurriculumTopic> lockAll(UUID ownerId);

  long countByOwnerIdAndIdIn(UUID ownerId, Set<UUID> ids);

  @Query(
      "select coalesce(max(t.position), -1) from CurriculumTopic t"
          + " where t.ownerId = ?1 and t.level = ?2")
  int lastPosition(UUID ownerId, CefrLevel level);
}
