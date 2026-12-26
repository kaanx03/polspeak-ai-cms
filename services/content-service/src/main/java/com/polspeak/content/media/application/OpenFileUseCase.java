package com.polspeak.content.media.application;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.content.access.domain.LearnerRepository;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.media.domain.FileStore;
import com.polspeak.content.media.domain.MediaFile;
import com.polspeak.content.media.domain.MediaFileRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Decides who may read a file, and finds its content. */
@Service
public class OpenFileUseCase {

  private final MediaFileRepository files;
  private final LearnerRepository learners;
  private final LessonRepository lessons;
  private final FileStore store;

  OpenFileUseCase(
      MediaFileRepository files,
      LearnerRepository learners,
      LessonRepository lessons,
      FileStore store) {
    this.files = files;
    this.learners = learners;
    this.lessons = lessons;
    this.store = store;
  }

  /** A file and where its content is. */
  public record OpenedFile(MediaFile file, Path content) {}

  public OpenedFile open(CurrentUser user, UUID id) {
    var file =
        files.findById(id).filter(f -> mayRead(user, f)).orElseThrow(MediaProblems::fileNotFound);
    var content = store.locate(id);
    if (!Files.isReadable(content)) {
      throw MediaProblems.fileNotFound();
    }
    return new OpenedFile(file, content);
  }

  private boolean mayRead(CurrentUser user, MediaFile file) {
    return switch (user.role()) {
      case "TEACHER" -> file.ownerId().equals(user.id());
      case "STUDENT" ->
          file.learnerId() == null
              ? lessons.studentSees(user.id(), file.ownerId(), file.address())
              : learners.existsByLearnerIdAndUserId(file.learnerId(), user.id());
      default -> false;
    };
  }
}
