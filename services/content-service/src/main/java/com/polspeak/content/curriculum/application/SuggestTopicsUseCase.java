package com.polspeak.content.curriculum.application;

import com.polspeak.content.curriculum.domain.TopicOrder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Suggests what to teach next, following the prerequisites. */
@Service
public class SuggestTopicsUseCase {

  private final TopicCatalog catalog;
  private final TopicLessons lessons;

  SuggestTopicsUseCase(TopicCatalog catalog, TopicLessons lessons) {
    this.catalog = catalog;
    this.lessons = lessons;
  }

  /** The first topic that is not covered although all its prerequisites are. */
  public Optional<TopicSnapshot> next(UUID ownerId, Set<UUID> covered) {
    List<TopicSnapshot> topics = catalog.ofOwner(ownerId).topics();
    return order(topics).next(covered).map(byId(topics)::get);
  }

  /** The topics nobody wrote a lesson for yet, in the order of teaching. */
  public List<TopicSnapshot> withoutLesson(UUID ownerId) {
    List<TopicSnapshot> topics = catalog.ofOwner(ownerId).topics();
    Map<UUID, TopicSnapshot> byId = byId(topics);
    Set<UUID> taught = lessons.topicsWithLesson(ownerId);
    return order(topics).ids().stream()
        .filter(id -> !taught.contains(id))
        .map(id -> byId.get(id))
        .toList();
  }

  private static TopicOrder order(List<TopicSnapshot> topics) {
    return TopicOrder.of(
        topics.stream()
            .map(t -> new TopicOrder.Entry(t.id(), t.level(), t.position(), t.prerequisites()))
            .toList());
  }

  private static Map<UUID, TopicSnapshot> byId(List<TopicSnapshot> topics) {
    return topics.stream().collect(Collectors.toMap(TopicSnapshot::id, Function.identity()));
  }
}
