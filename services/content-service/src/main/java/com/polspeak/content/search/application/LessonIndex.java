package com.polspeak.content.search.application;

import com.polspeak.content.lesson.application.LessonSnapshot;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.domain.LessonStatus;
import com.polspeak.content.search.domain.Hit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * The search indexes of all teachers, in memory. The database stays the only truth: a lesson is
 * always read again before it is indexed, so repeated and late events do no harm.
 */
@Service
public class LessonIndex {

  private record Indexed(UUID ownerId, int version) {}

  private final LessonRepository lessons;
  private final double duplicateFrom;
  private final Map<UUID, TeacherIndex> teachers = new ConcurrentHashMap<>();
  private final Map<UUID, Indexed> indexed = new HashMap<>();

  LessonIndex(
      LessonRepository lessons, @Value("${polspeak.search.duplicate-from}") double duplicateFrom) {
    this.lessons = lessons;
    this.duplicateFrom = duplicateFrom;
  }

  /** Brings one lesson up to date. One at a time, so that an older state never comes last. */
  public synchronized void refresh(UUID lessonId) {
    lessons
        .findById(lessonId)
        .map(LessonSnapshot::of)
        .filter(lesson -> lesson.status() != LessonStatus.ARCHIVED)
        .ifPresentOrElse(this::put, () -> remove(lessonId));
  }

  /** Brings all lessons up to date that changed without an event reaching this copy. */
  public synchronized int synchronise() {
    int changed = 0;
    var gone = new HashSet<>(indexed.keySet());
    for (LessonRepository.LessonVersion stored : lessons.versions()) {
      gone.remove(stored.getId());
      Indexed known = indexed.get(stored.getId());
      if (known == null || known.version() != stored.getVersion()) {
        refresh(stored.getId());
        changed++;
      }
    }
    gone.forEach(this::remove);
    return changed + gone.size();
  }

  /** The lessons of a teacher that fit a text best. */
  public List<Hit> search(UUID ownerId, String text, int limit) {
    TeacherIndex index = teachers.get(ownerId);
    return index == null ? List.of() : index.search(text, limit);
  }

  /** The lessons of a teacher that say nearly the same as a text, the most similar first. */
  public List<Hit> duplicatesOf(UUID ownerId, String text) {
    TeacherIndex index = teachers.get(ownerId);
    return index == null ? List.of() : index.duplicatesOf(text);
  }

  private void put(LessonSnapshot lesson) {
    teachers.computeIfAbsent(lesson.ownerId(), _ -> new TeacherIndex(duplicateFrom)).put(lesson);
    indexed.put(lesson.id(), new Indexed(lesson.ownerId(), lesson.version()));
  }

  private void remove(UUID lessonId) {
    Indexed known = indexed.remove(lessonId);
    if (known == null) {
      return;
    }
    TeacherIndex index = teachers.get(known.ownerId());
    if (index != null) {
      index.remove(lessonId);
    }
  }
}
