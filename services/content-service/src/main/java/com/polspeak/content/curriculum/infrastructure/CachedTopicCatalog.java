package com.polspeak.content.curriculum.infrastructure;

import com.polspeak.content.curriculum.application.TopicCatalog;
import com.polspeak.content.curriculum.application.TopicList;
import com.polspeak.content.curriculum.application.TopicSnapshot;
import com.polspeak.content.curriculum.application.TopicsChanged;
import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import java.util.UUID;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** The topic list of each owner, kept in the cache "topics" until it changes. */
@Component
class CachedTopicCatalog implements TopicCatalog {

  private final CurriculumTopicRepository topics;

  CachedTopicCatalog(CurriculumTopicRepository topics) {
    this.topics = topics;
  }

  @Override
  @Cacheable(cacheNames = "topics", key = "#ownerId")
  public TopicList ofOwner(UUID ownerId) {
    return new TopicList(
        topics.findByOwnerIdOrderByLevelAscPositionAscTitleAsc(ownerId).stream()
            .map(TopicSnapshot::of)
            .toList());
  }

  /** Runs after the commit, so that nobody can cache the old list again in between. */
  @TransactionalEventListener
  @CacheEvict(cacheNames = "topics", key = "#change.ownerId()")
  public void forget(TopicsChanged change) {
    // The annotation does the work.
  }
}
