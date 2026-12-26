package com.polspeak.ai.provider.infrastructure;

import org.jspecify.annotations.Nullable;

/** The main model and the one that takes over, each with its own time limit and circuit breaker. */
record GuardedModels(GuardedLessonModel main, @Nullable GuardedLessonModel fallback)
    implements AutoCloseable {

  @Override
  public void close() {
    main.close();
    if (fallback != null) {
      fallback.close();
    }
  }
}
