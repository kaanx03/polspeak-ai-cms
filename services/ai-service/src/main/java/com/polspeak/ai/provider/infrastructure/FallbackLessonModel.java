package com.polspeak.ai.provider.infrastructure;

import com.polspeak.ai.budget.domain.BudgetSpentException;
import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelOutputException;
import com.polspeak.ai.provider.domain.ModelReply;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Asks a second model if the first one gives no answer or one that cannot be used. */
final class FallbackLessonModel implements LessonModel {

  private static final Logger LOG = LoggerFactory.getLogger(FallbackLessonModel.class);

  private final LessonModel main;
  private final LessonModel fallback;

  FallbackLessonModel(LessonModel main, LessonModel fallback) {
    this.main = main;
    this.fallback = fallback;
  }

  @Override
  public String provider() {
    return main.provider();
  }

  @Override
  public String model() {
    return main.model();
  }

  @Override
  public ModelReply generate(LessonPrompt prompt) {
    try {
      return main.generate(prompt);
    } catch (ProviderUnavailableException e) {
      announce(e);
      return fallback.generate(prompt);
    } catch (ModelOutputException e) {
      announce(e);
      return afterUnusable(e, prompt);
    }
  }

  /** The tokens of the unusable answer are paid too, so they are part of the result. */
  private ModelReply afterUnusable(ModelOutputException first, LessonPrompt prompt) {
    try {
      ModelReply reply = fallback.generate(prompt);
      return new ModelReply(
          reply.model(),
          reply.content(),
          first.inputTokens() + reply.inputTokens(),
          first.outputTokens() + reply.outputTokens());
    } catch (ModelOutputException second) {
      throw new ModelOutputException(
          second.getMessage(),
          first.inputTokens() + second.inputTokens(),
          first.outputTokens() + second.outputTokens());
    } catch (ProviderUnavailableException | BudgetSpentException second) {
      throw first;
    }
  }

  private void announce(RuntimeException problem) {
    LOG.warn("{} is asked instead of {}: {}", fallback.model(), main.model(), problem.getMessage());
  }
}
