package com.polspeak.ai.generation.infrastructure;

import com.polspeak.ai.client.content.model.RelatedLessonsRequestDto;
import com.polspeak.ai.generation.domain.Excerpt;
import com.polspeak.ai.generation.domain.SimilarLessons;
import com.polspeak.ai.quality.domain.ExistingLessons;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Asks content-service, whose index knows all lessons of a teacher. */
@Component
class HttpExistingLessons implements SimilarLessons, ExistingLessons {

  private final ContentCalls content;

  HttpExistingLessons(ContentCalls content) {
    this.content = content;
  }

  @Override
  public List<Excerpt> find(UUID ownerId, String text) {
    var request = new RelatedLessonsRequestDto(ownerId, text);
    return content.ask(api -> api.findSimilarLessons(request)).orElse(List.of()).stream()
        .filter(lesson -> !lesson.getExcerpt().isBlank())
        .map(l -> new Excerpt(l.getTitle(), l.getExcerpt(), l.getScore()))
        .toList();
  }

  @Override
  public Optional<Duplicate> nearDuplicate(UUID ownerId, String text) {
    var request = new RelatedLessonsRequestDto(ownerId, text);
    return content.ask(api -> api.findDuplicateLessons(request)).orElse(List.of()).stream()
        .findFirst()
        .map(lesson -> new Duplicate(lesson.getTitle(), lesson.getSimilarity()));
  }
}
