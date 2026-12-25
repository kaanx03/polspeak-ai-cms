package com.polspeak.ai.editor.application;

import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.quality.domain.LevelEstimate;
import com.polspeak.ai.quality.domain.LevelEstimator;
import com.polspeak.ai.quality.domain.LevelText;
import com.polspeak.common.web.ProblemException;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Estimates the level of a text or of modules. No model is asked. */
@Service
public class EstimateLevelUseCase {

  private final LevelEstimator estimator;

  EstimateLevelUseCase(LevelEstimator estimator) {
    this.estimator = estimator;
  }

  public LevelEstimate estimate(@Nullable String text, @Nullable List<LessonModule> modules) {
    String judged;
    if (text != null && modules == null) {
      judged = text;
    } else if (text == null && modules != null) {
      judged = LevelText.of(modules);
    } else {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "Send either a text or modules.");
    }
    return estimator
        .estimate(judged)
        .orElseThrow(() ->
            new ProblemException(HttpStatus.UNPROCESSABLE_CONTENT, "There are no words to judge."));
  }
}
