package com.polspeak.content.demo;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.content.media.application.LibraryUseCase;
import com.polspeak.content.media.application.UploadFileUseCase;
import com.polspeak.content.media.application.UploadFileUseCase.Upload;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Puts three files made for this project into an empty library of the demonstration teacher. */
@Component
@ConditionalOnBooleanProperty("polspeak.demo-data")
class DemoFiles implements ApplicationRunner {

  private static final List<String> NAMES =
      List.of("worksheet-verb-to-be.pdf", "prepositions-of-place.png", "stress-pattern-banana.wav");

  private static final Logger LOG = LoggerFactory.getLogger(DemoFiles.class);

  private final LibraryUseCase library;
  private final UploadFileUseCase uploadFile;

  DemoFiles(LibraryUseCase library, UploadFileUseCase uploadFile) {
    this.library = library;
    this.uploadFile = uploadFile;
  }

  @Override
  public void run(ApplicationArguments args) throws IOException {
    if (!library.list(DemoData.OWNER).isEmpty()) {
      return;
    }
    var teacher = new CurrentUser(DemoData.OWNER, "TEACHER");
    for (String name : NAMES) {
      uploadFile.upload(
          teacher, new Upload(new ClassPathResource("demo/" + name), name, null, null));
    }
    LOG.info("Demonstration files are created");
  }
}
