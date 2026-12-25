package com.polspeak.content.lesson.application;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.content.access.domain.LessonAccessRepository;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.domain.LessonStatus;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Reads one lesson for a teacher who owns it or a student it is assigned to. */
@Service
public class GetLessonUseCase {

  private final LessonReader reader;
  private final LessonRepository lessons;
  private final LessonAccessRepository access;
  private final TopicTitles titles;

  GetLessonUseCase(
      LessonReader reader,
      LessonRepository lessons,
      LessonAccessRepository access,
      TopicTitles titles) {
    this.reader = reader;
    this.lessons = lessons;
    this.access = access;
    this.titles = titles;
  }

  public LessonDetails get(CurrentUser user, UUID id) {
    var lesson = reader.find(id).orElseThrow(LessonProblems::notFound);
    boolean allowed =
        switch (user.role()) {
          case "TEACHER" -> lesson.ownerId().equals(user.id());
          // Asked of the database each time: the cached status must not decide who sees what.
          case "STUDENT" ->
              access.isAssigned(user.id(), id)
                  && lessons.existsByIdAndStatus(id, LessonStatus.PUBLISHED);
          default -> false;
        };
    if (!allowed) {
      throw LessonProblems.notFound();
    }
    return titles.describe(lesson);
  }
}
