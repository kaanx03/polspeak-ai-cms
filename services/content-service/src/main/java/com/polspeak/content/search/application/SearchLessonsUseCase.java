package com.polspeak.content.search.application;

import com.polspeak.content.lesson.application.LessonDetails;
import com.polspeak.content.lesson.application.LessonSnapshot;
import com.polspeak.content.lesson.application.TopicTitles;
import com.polspeak.content.lesson.domain.Lesson;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.search.domain.Hit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Finds the lessons of a teacher that contain the searched words, the best first. */
@Service
public class SearchLessonsUseCase {

  private final LessonIndex index;
  private final LessonRepository lessons;
  private final TopicTitles titles;

  SearchLessonsUseCase(LessonIndex index, LessonRepository lessons, TopicTitles titles) {
    this.index = index;
    this.lessons = lessons;
    this.titles = titles;
  }

  public List<LessonDetails> search(UUID ownerId, String text, int limit) {
    List<UUID> ids = index.search(ownerId, text, limit).stream().map(Hit::lessonId).toList();
    Map<UUID, Lesson> found =
        lessons.findAllById(ids).stream()
            .collect(Collectors.toMap(Lesson::id, Function.identity()));
    // A lesson that was just deleted may still be in the index.
    return ids.stream()
        .map(found::get)
        .filter(Objects::nonNull)
        .map(LessonSnapshot::of)
        .map(titles::describe)
        .toList();
  }
}
