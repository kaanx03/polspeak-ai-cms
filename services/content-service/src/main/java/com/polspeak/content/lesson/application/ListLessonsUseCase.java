package com.polspeak.content.lesson.application;

import com.polspeak.content.lesson.domain.Lesson;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.domain.LessonStatus;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/** Lists the lessons of a teacher. */
@Service
public class ListLessonsUseCase {

  private static final Sort ORDER = Sort.by("level", "position", "createdAt", "id");

  private final LessonRepository lessons;
  private final TopicTitles titles;

  ListLessonsUseCase(LessonRepository lessons, TopicTitles titles) {
    this.lessons = lessons;
    this.titles = titles;
  }

  public LessonList list(UUID ownerId, LessonQuery query) {
    var found =
        lessons.findAll(
            matching(ownerId, query), PageRequest.of(query.page(), query.size(), ORDER));
    return new LessonList(
        found.stream().map(LessonSnapshot::of).map(titles::describe).toList(),
        query.page(),
        query.size(),
        found.getTotalElements());
  }

  private static Specification<Lesson> matching(UUID ownerId, LessonQuery query) {
    return (lesson, _, criteria) -> {
      var conditions = new ArrayList<Predicate>();
      conditions.add(criteria.equal(lesson.get("ownerId"), ownerId));
      if (query.level() != null) {
        conditions.add(criteria.equal(lesson.get("level"), query.level()));
      }
      if (query.topicId() != null) {
        conditions.add(criteria.equal(lesson.get("topicId"), query.topicId()));
      }
      if (query.status() != null) {
        conditions.add(criteria.equal(lesson.get("status"), query.status()));
      } else {
        conditions.add(criteria.notEqual(lesson.get("status"), LessonStatus.ARCHIVED));
      }
      return criteria.and(conditions.toArray(Predicate[]::new));
    };
  }
}
