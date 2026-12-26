package com.polspeak.content.media.infrastructure;

import com.polspeak.content.media.domain.FileStore;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Keeps files in a folder that all copies of the service share. */
@Component
class VolumeFileStore implements FileStore {

  private static final Logger LOG = LoggerFactory.getLogger(VolumeFileStore.class);

  private final Path root;

  VolumeFileStore(@Value("${polspeak.files.folder}") Path root) {
    this.root = root.toAbsolutePath().normalize();
  }

  @Override
  public long save(UUID id, InputStream content) throws IOException {
    Files.createDirectories(root);
    try {
      return Files.copy(content, locate(id));
    } catch (IOException e) {
      delete(id);
      throw e;
    }
  }

  /** The name is the id alone, so nothing a person types becomes part of a path. */
  @Override
  public Path locate(UUID id) {
    return root.resolve(id.toString());
  }

  @Override
  public void delete(UUID id) {
    try {
      Files.deleteIfExists(locate(id));
    } catch (IOException e) {
      LOG.warn("File {} could not be deleted", id, e);
    }
  }
}
