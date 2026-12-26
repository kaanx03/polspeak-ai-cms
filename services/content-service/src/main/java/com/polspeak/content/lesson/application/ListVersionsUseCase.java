package com.polspeak.content.lesson.application;

import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.domain.SavedVersionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lists the saved versions of a lesson, the newest first. */
@Service
public class ListVersionsUseCase {

  private static final Limit MOST = Limit.of(1000);

  private final LessonRepository lessons;
  private final SavedVersionRepository versions;

  ListVersionsUseCase(LessonRepository lessons, SavedVersionRepository versions) {
    this.lessons = lessons;
    this.versions = versions;
  }

  @Transactional(readOnly = true)
  public List<SavedVersionRepository.Entry> list(UUID ownerId, UUID lessonId) {
    if (lessons.findByIdAndOwnerId(lessonId, ownerId).isEmpty()) {
      throw LessonProblems.notFound();
    }
    return versions.list(lessonId, MOST);
  }
}
