package com.polspeak.content.lesson.application;

import com.polspeak.common.web.ProblemException;
import com.polspeak.content.lesson.domain.LessonRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves the manual order of lessons, all of it or nothing. */
@Service
public class ReorderLessonsUseCase {

  private final LessonRepository lessons;
  private final ApplicationEventPublisher changes;

  ReorderLessonsUseCase(LessonRepository lessons, ApplicationEventPublisher changes) {
    this.lessons = lessons;
    this.changes = changes;
  }

  @Transactional
  public void reorder(UUID ownerId, List<LessonMove> moves) {
    if (moves.stream().map(LessonMove::id).distinct().count() < moves.size()) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "A lesson is listed more than once.");
    }
    for (LessonMove move : moves) {
      if (lessons.move(move.id(), ownerId, move.position()) == 0) {
        throw LessonProblems.notFound();
      }
      changes.publishEvent(new LessonChanged(move.id()));
    }
  }
}
