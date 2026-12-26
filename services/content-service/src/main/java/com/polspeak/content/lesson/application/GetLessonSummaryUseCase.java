package com.polspeak.content.lesson.application;

import com.polspeak.content.lesson.domain.LessonRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Reads the facts about a lesson that another service needs. */
@Service
public class GetLessonSummaryUseCase {

  private final LessonRepository lessons;

  GetLessonSummaryUseCase(LessonRepository lessons) {
    this.lessons = lessons;
  }

  public LessonSnapshot get(UUID ownerId, UUID id) {
    return lessons
        .findByIdAndOwnerId(id, ownerId)
        .map(LessonSnapshot::of)
        .orElseThrow(LessonProblems::notFound);
  }
}
