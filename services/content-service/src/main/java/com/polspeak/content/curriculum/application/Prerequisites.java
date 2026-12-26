package com.polspeak.content.curriculum.application;

import com.polspeak.content.curriculum.domain.CurriculumTopic;
import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import com.polspeak.content.curriculum.domain.TopicCircleException;
import com.polspeak.content.curriculum.domain.TopicOrder;
import com.polspeak.content.curriculum.domain.TopicRuleException;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Checks what topics need before them. */
@Component
class Prerequisites {

  private final CurriculumTopicRepository topics;

  Prerequisites(CurriculumTopicRepository topics) {
    this.topics = topics;
  }

  void requireKnown(UUID ownerId, Set<UUID> ids) {
    if (!ids.isEmpty() && topics.countByOwnerIdAndIdIn(ownerId, ids) != ids.size()) {
      throw new TopicRuleException("A prerequisite was not found among your topics.");
    }
  }

  /** Refuses topics that need each other, and names them. */
  static void requireNoCircle(Collection<CurriculumTopic> topics) {
    try {
      TopicOrder.of(topics.stream().map(CurriculumTopic::orderEntry).toList());
    } catch (TopicCircleException e) {
      Map<UUID, String> titles =
          topics.stream().collect(Collectors.toMap(CurriculumTopic::id, CurriculumTopic::title));
      throw new TopicRuleException(
          "These topics would need each other in a circle: "
              + e.circle().stream().map(titles::get).collect(Collectors.joining(" → "))
              + ".");
    }
  }
}
