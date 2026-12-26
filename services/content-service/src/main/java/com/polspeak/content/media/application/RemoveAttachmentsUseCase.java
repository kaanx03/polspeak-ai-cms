package com.polspeak.content.media.application;

import com.polspeak.content.media.domain.MediaFileRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Deletes attachments whose homework, conversation or student is gone. */
@Service
public class RemoveAttachmentsUseCase {

  private final MediaFileRepository files;
  private final RemoveFiles removeFiles;

  RemoveAttachmentsUseCase(MediaFileRepository files, RemoveFiles removeFiles) {
    this.files = files;
    this.removeFiles = removeFiles;
  }

  @Transactional
  public void removeAll(UUID learnerId) {
    removeFiles.remove(files.findByLearnerId(learnerId));
  }

  /** Files of the library or of another student stay, whatever the list says. */
  @Transactional
  public void remove(UUID learnerId, List<UUID> ids) {
    if (!ids.isEmpty()) {
      removeFiles.remove(files.findByLearnerIdAndIdIn(learnerId, ids));
    }
  }
}
