package com.polspeak.content.curriculum.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Topics, always looked up together with their owner. */
public interface CurriculumTopicRepository extends JpaRepository<CurriculumTopic, UUID> {

  Optional<CurriculumTopic> findByIdAndOwnerId(UUID id, UUID ownerId);

  boolean existsByIdAndOwnerId(UUID id, UUID ownerId);

  boolean existsByOwnerId(UUID ownerId);

  List<CurriculumTopic> findByOwnerIdOrderByLevelAscPositionAscTitleAsc(UUID ownerId);

  @Query(
      "select coalesce(max(t.position), -1) from CurriculumTopic t"
          + " where t.ownerId = ?1 and t.level = ?2")
  int lastPosition(UUID ownerId, CefrLevel level);
}
