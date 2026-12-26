package com.polspeak.content.media.application;

import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.domain.LessonRepository.LessonReference;
import com.polspeak.content.media.domain.FolderRepository;
import com.polspeak.content.media.domain.MediaFile;
import com.polspeak.content.media.domain.MediaFileRepository;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The files in the library of a teacher. */
@Service
public class LibraryUseCase {

  private final MediaFileRepository files;
  private final FolderRepository folders;
  private final LessonRepository lessons;
  private final RemoveFiles removeFiles;

  LibraryUseCase(
      MediaFileRepository files,
      FolderRepository folders,
      LessonRepository lessons,
      RemoveFiles removeFiles) {
    this.files = files;
    this.folders = folders;
    this.lessons = lessons;
    this.removeFiles = removeFiles;
  }

  public List<MediaFile> list(UUID ownerId) {
    return files.findTop1000ByOwnerIdAndLearnerIdIsNullOrderByCreatedAtDesc(ownerId);
  }

  @Transactional
  public MediaFile change(UUID ownerId, UUID id, Consumer<MediaFile> changes) {
    var file =
        files
            .findByIdAndOwnerIdAndLearnerIdIsNull(id, ownerId)
            .orElseThrow(MediaProblems::fileNotFound);
    changes.accept(file);
    if (file.folderId() != null && !folders.existsByIdAndOwnerId(file.folderId(), ownerId)) {
      throw MediaProblems.folderNotFound();
    }
    return file;
  }

  /** Lessons in which the file would be missing after it is deleted. */
  public List<LessonReference> lessonsWith(UUID ownerId, UUID id) {
    var file = files.findByIdAndOwnerId(id, ownerId).orElseThrow(MediaProblems::fileNotFound);
    return lessons.usingFile(ownerId, file.address());
  }

  @Transactional
  public void delete(UUID ownerId, UUID id) {
    removeFiles.remove(
        List.of(files.findByIdAndOwnerId(id, ownerId).orElseThrow(MediaProblems::fileNotFound)));
  }
}
