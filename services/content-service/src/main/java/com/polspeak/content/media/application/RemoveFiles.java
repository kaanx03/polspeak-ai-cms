package com.polspeak.content.media.application;

import com.polspeak.content.media.domain.FileStore;
import com.polspeak.content.media.domain.MediaFile;
import com.polspeak.content.media.domain.MediaFileRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Deletes files. Their content goes after the commit, because it cannot be rolled back. */
@Component
class RemoveFiles {

  private final MediaFileRepository files;
  private final FileStore store;
  private final ApplicationEventPublisher changes;

  RemoveFiles(MediaFileRepository files, FileStore store, ApplicationEventPublisher changes) {
    this.files = files;
    this.store = store;
    this.changes = changes;
  }

  record FilesRemoved(List<UUID> ids) {}

  void remove(List<MediaFile> removed) {
    files.deleteAll(removed);
    changes.publishEvent(new FilesRemoved(removed.stream().map(MediaFile::id).toList()));
  }

  @TransactionalEventListener
  void deleteContent(FilesRemoved removed) {
    removed.ids().forEach(store::delete);
  }
}
