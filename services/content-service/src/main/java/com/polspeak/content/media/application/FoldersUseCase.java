package com.polspeak.content.media.application;

import com.polspeak.content.media.domain.Folder;
import com.polspeak.content.media.domain.FolderRepository;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The folders in the library of a teacher. */
@Service
public class FoldersUseCase {

  private final FolderRepository folders;
  private final Clock clock;

  FoldersUseCase(FolderRepository folders, Clock clock) {
    this.folders = folders;
    this.clock = clock;
  }

  public List<Folder> list(UUID ownerId) {
    return folders.findTop1000ByOwnerIdOrderByName(ownerId);
  }

  public Folder create(UUID ownerId, String name, String color) {
    return folders.save(
        new Folder(ownerId, name, color, clock.instant().truncatedTo(ChronoUnit.MICROS)));
  }

  @Transactional
  public Folder change(UUID ownerId, UUID id, @Nullable String name, @Nullable String color) {
    var folder = find(ownerId, id);
    folder.change(
        Objects.requireNonNullElse(name, folder.name()),
        Objects.requireNonNullElse(color, folder.color()));
    return folder;
  }

  /** The database moves the files in it out of the folder. */
  @Transactional
  public void delete(UUID ownerId, UUID id) {
    folders.delete(find(ownerId, id));
  }

  private Folder find(UUID ownerId, UUID id) {
    return folders.findByIdAndOwnerId(id, ownerId).orElseThrow(MediaProblems::folderNotFound);
  }
}
