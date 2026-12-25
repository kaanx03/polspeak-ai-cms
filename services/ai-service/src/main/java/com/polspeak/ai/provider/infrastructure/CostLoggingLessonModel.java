package com.polspeak.ai.provider.infrastructure;

import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelReply;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Writes what each call used to the log, never what it said. */
final class CostLoggingLessonModel implements LessonModel {

  private static final Logger LOG = LoggerFactory.getLogger(CostLoggingLessonModel.class);

  private final LessonModel next;

  CostLoggingLessonModel(LessonModel next) {
    this.next = next;
  }

  @Override
  public String provider() {
    return next.provider();
  }

  @Override
  public String model() {
    return next.model();
  }

  @Override
  public ModelReply generate(LessonPrompt prompt) {
    long start = System.nanoTime();
    ModelReply reply = next.generate(prompt);
    LOG.info(
        "{} {} {}: {} input and {} output tokens in {} ms",
        next.provider(),
        next.model(),
        prompt.task(),
        reply.inputTokens(),
        reply.outputTokens(),
        TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
    return reply;
  }
}
