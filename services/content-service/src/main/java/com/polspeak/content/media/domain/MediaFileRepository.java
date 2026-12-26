package com.polspeak.content.media.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Uploaded files. */
public interface MediaFileRepository extends JpaRepository<MediaFile, UUID> {

  Optional<MediaFile> findByIdAndOwnerId(UUID id, UUID ownerId);

  Optional<MediaFile> findByIdAndOwnerIdAndLearnerIdIsNull(UUID id, UUID ownerId);

  List<MediaFile> findTop1000ByOwnerIdAndLearnerIdIsNullOrderByCreatedAtDesc(UUID ownerId);

  List<MediaFile> findByLearnerId(UUID learnerId);

  List<MediaFile> findByLearnerIdAndIdIn(UUID learnerId, Collection<UUID> ids);
}
