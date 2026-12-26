package com.polspeak.content.media.domain;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.UUID;

/** Keeps the content of the files. */
public interface FileStore {

  /**
   * Stores a file.
   *
   * @return the number of bytes
   */
  long save(UUID id, InputStream content) throws IOException;

  Path locate(UUID id);

  /** Deletes a file. A missing one is no failure. */
  void delete(UUID id);
}
