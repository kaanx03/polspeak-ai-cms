package com.polspeak.content.media.application;

import com.polspeak.content.media.domain.FileFormat;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.apache.tika.Tika;
import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Component;

/** Finds the real format of a file from its content, whatever its name or the browser says. */
@Component
class FormatDetector {

  private static final String UNKNOWN = "application/octet-stream";
  private static final int MOST_ENTRIES = 1000;

  private final Tika tika = new Tika();

  Optional<FileFormat> detect(InputStreamSource file, String name) throws IOException {
    // With a name, Tika trusts it for content it does not know. So the content comes first.
    try (InputStream content = file.getInputStream()) {
      if (tika.detect(content).equals(UNKNOWN)) {
        return Optional.empty();
      }
    }
    Optional<FileFormat> format;
    // The name only tells apart formats that begin in the same way.
    try (InputStream content = file.getInputStream()) {
      format = FileFormat.of(tika.detect(content, name));
    }
    if (format.isEmpty()) {
      return format;
    }
    return switch (format.get()) {
      case DOCX -> contains(file, "word/") ? format : Optional.empty();
      case XLSX -> contains(file, "xl/") ? format : Optional.empty();
      case PPTX -> contains(file, "ppt/") ? format : Optional.empty();
      default -> format;
    };
  }

  /** Office files are archives with a folder of their own. */
  private static boolean contains(InputStreamSource file, String folder) throws IOException {
    try (var archive = new ZipInputStream(file.getInputStream())) {
      for (int i = 0; i < MOST_ENTRIES; i++) {
        ZipEntry entry = archive.getNextEntry();
        if (entry == null) {
          return false;
        }
        if (entry.getName().startsWith(folder)) {
          return true;
        }
      }
      return false;
    }
  }
}
