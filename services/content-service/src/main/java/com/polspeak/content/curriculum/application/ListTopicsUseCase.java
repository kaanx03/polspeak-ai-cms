package com.polspeak.content.curriculum.application;

import com.polspeak.content.curriculum.domain.CefrLevel;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

/** Lists the topics of a teacher. */
@Service
public class ListTopicsUseCase {

  private final TopicCatalog catalog;

  ListTopicsUseCase(TopicCatalog catalog) {
    this.catalog = catalog;
  }

  public List<TopicSnapshot> list(UUID ownerId, @Nullable CefrLevel level) {
    return catalog.ofOwner(ownerId).topics().stream()
        .filter(t -> level == null || t.level() == level)
        .toList();
  }
}
