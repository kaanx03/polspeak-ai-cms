package com.polspeak.content.search.application;

import com.polspeak.content.lesson.application.LessonReader;
import com.polspeak.content.search.domain.Hit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Lessons of a teacher that help the generation of a new one, or that it would repeat. */
@Service
public class FindRelatedLessonsUseCase {

  private final LessonIndex index;
  private final LessonReader lessons;

  FindRelatedLessonsUseCase(LessonIndex index, LessonReader lessons) {
    this.index = index;
    this.lessons = lessons;
  }

  public List<RelatedLesson> similar(UUID ownerId, String text, int limit) {
    return read(index.search(ownerId, text, limit));
  }

  public List<RelatedLesson> duplicates(UUID ownerId, String text) {
    return read(index.duplicatesOf(ownerId, text));
  }

  private List<RelatedLesson> read(List<Hit> hits) {
    return hits.stream()
        .flatMap(hit ->
            lessons.find(hit.lessonId()).stream()
                .map(lesson -> new RelatedLesson(lesson, hit.score())))
        .toList();
  }
}
