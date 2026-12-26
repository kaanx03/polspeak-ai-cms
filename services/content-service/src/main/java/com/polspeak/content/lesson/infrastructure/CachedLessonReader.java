package com.polspeak.content.lesson.infrastructure;

import com.polspeak.content.lesson.application.LessonChanged;
import com.polspeak.content.lesson.application.LessonReader;
import com.polspeak.content.lesson.application.LessonSnapshot;
import com.polspeak.content.lesson.domain.LessonRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Single lessons, kept in the cache "lessons" until they change. */
@Component
class CachedLessonReader implements LessonReader {

  private final LessonRepository lessons;

  CachedLessonReader(LessonRepository lessons) {
    this.lessons = lessons;
  }

  @Override
  @Cacheable(cacheNames = "lessons", key = "#id", unless = "#result == null")
  public Optional<LessonSnapshot> find(UUID id) {
    return lessons.findById(id).map(LessonSnapshot::of);
  }

  /** Runs after the commit, so that nobody can cache the old lesson again in between. */
  @TransactionalEventListener
  @CacheEvict(cacheNames = "lessons", key = "#change.lessonId()")
  public void forget(LessonChanged change) {
    // The annotation does the work.
  }
}
