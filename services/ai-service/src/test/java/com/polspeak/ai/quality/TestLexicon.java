package com.polspeak.ai.quality;

import com.polspeak.ai.quality.domain.LevelEstimator;
import com.polspeak.ai.quality.infrastructure.ClasspathLexicon;

/** The estimator with the packed word lists, loaded once. */
public final class TestLexicon {

  public static final LevelEstimator ESTIMATOR = new LevelEstimator(ClasspathLexicon.load());

  private TestLexicon() {}
}
