package com.polspeak.content.media.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Folders of the libraries. */
public interface FolderRepository extends JpaRepository<Folder, UUID> {

  Optional<Folder> findByIdAndOwnerId(UUID id, UUID ownerId);

  boolean existsByIdAndOwnerId(UUID id, UUID ownerId);

  List<Folder> findTop1000ByOwnerIdOrderByName(UUID ownerId);
}
