package com.polspeak.content.media.application;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.common.web.ProblemException;
import com.polspeak.content.access.domain.Learner;
import com.polspeak.content.access.domain.LearnerRepository;
import com.polspeak.content.media.domain.FileFormat;
import com.polspeak.content.media.domain.FileStore;
import com.polspeak.content.media.domain.FolderRepository;
import com.polspeak.content.media.domain.MediaFile;
import com.polspeak.content.media.domain.MediaFileRepository;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.core.io.InputStreamSource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Stores a file in the library of a teacher, or as an attachment for one student. */
@Service
public class UploadFileUseCase {

  private final MediaFileRepository files;
  private final FolderRepository folders;
  private final LearnerRepository learners;
  private final FileStore store;
  private final Clock clock;
  private final FormatDetector detector;

  UploadFileUseCase(
      MediaFileRepository files,
      FolderRepository folders,
      LearnerRepository learners,
      FileStore store,
      FormatDetector detector,
      Clock clock) {
    this.files = files;
    this.folders = folders;
    this.learners = learners;
    this.store = store;
    this.detector = detector;
    this.clock = clock;
  }

  /** What was sent, before anything about it is known to be true. */
  public record Upload(
      InputStreamSource content, String name, @Nullable UUID folderId, @Nullable UUID learnerId) {}

  public MediaFile upload(CurrentUser user, Upload upload) throws IOException {
    @Nullable Learner learner = learner(user, upload.learnerId());
    UUID ownerId = learner == null ? user.id() : learner.ownerId();
    if (upload.folderId() != null
        && (learner != null || !folders.existsByIdAndOwnerId(upload.folderId(), ownerId))) {
      throw MediaProblems.folderNotFound();
    }
    FileFormat format = format(upload);

    UUID id = UUID.randomUUID();
    long size;
    try (InputStream content = upload.content().getInputStream()) {
      size = store.save(id, content);
    }
    try {
      if (size == 0) {
        throw new ProblemException(HttpStatus.UNPROCESSABLE_CONTENT, "The file is empty.");
      }
      var file =
          new MediaFile(
              id,
              ownerId,
              learner == null ? null : learner.id(),
              upload.name(),
              format,
              size,
              clock.instant().truncatedTo(ChronoUnit.MICROS));
      file.moveTo(upload.folderId());
      return files.save(file);
    } catch (RuntimeException e) {
      store.delete(id);
      throw e;
    }
  }

  /** The student an attachment is for: chosen by a teacher, or the signed-in student. */
  private @Nullable Learner learner(CurrentUser user, @Nullable UUID learnerId) {
    if (user.role().equals("STUDENT")) {
      return learners
          .findByUserId(user.id())
          .orElseThrow(
              () -> new ProblemException(HttpStatus.NOT_FOUND, "The student was not found."));
    }
    if (learnerId == null) {
      return null;
    }
    return learners
        .findById(learnerId)
        .filter(l -> l.ownerId().equals(user.id()))
        .orElseThrow(
            () -> new ProblemException(HttpStatus.NOT_FOUND, "The student was not found."));
  }

  private FileFormat format(Upload upload) throws IOException {
    return detector
        .detect(upload.content(), upload.name())
        .orElseThrow(() ->
            new ProblemException(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "This type of file is not supported. Use a PDF, picture, recording, video, "
                    + "Word, Excel or PowerPoint file, or plain text."));
  }
}
