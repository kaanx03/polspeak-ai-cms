package com.polspeak.content.search.infrastructure;

import com.polspeak.content.search.application.LessonIndex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Fills the index from the database. The service reports itself ready only afterwards. Later
 * comparisons find changes whose event did not arrive, for example while Kafka was down.
 */
@Component
@Order // after the demonstration data
class IndexStart implements ApplicationRunner {

  private static final Logger LOG = LoggerFactory.getLogger(IndexStart.class);

  private final LessonIndex index;

  IndexStart(LessonIndex index) {
    this.index = index;
  }

  @Override
  public void run(ApplicationArguments args) {
    long start = System.nanoTime();
    int lessons = index.synchronise();
    LOG.info("{} lessons indexed in {} ms", lessons, (System.nanoTime() - start) / 1_000_000);
  }

  @Scheduled(
      initialDelayString = "${polspeak.search.compare-every}",
      fixedDelayString = "${polspeak.search.compare-every}")
  void compare() {
    int changed = index.synchronise();
    if (changed > 0) {
      LOG.info("{} lessons were missing or outdated in the index", changed);
    }
  }
}
