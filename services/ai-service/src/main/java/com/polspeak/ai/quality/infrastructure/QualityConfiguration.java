package com.polspeak.ai.quality.infrastructure;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.quality.domain.ExistingLessons;
import com.polspeak.ai.quality.domain.LevelCheck;
import com.polspeak.ai.quality.domain.LevelEstimator;
import com.polspeak.ai.quality.domain.QualityGate;
import com.polspeak.ai.quality.domain.SafetyCheck;
import com.polspeak.ai.quality.domain.SimilarityCheck;
import com.polspeak.ai.quality.domain.StructureCheck;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class QualityConfiguration {

  @Bean
  LevelEstimator levelEstimator() {
    return new LevelEstimator(ClasspathLexicon.load());
  }

  @Bean
  QualityGate qualityGate(
      LevelEstimator estimator, ExistingLessons lessons, AiProperties properties) {
    var level = properties.level();
    return new QualityGate(
        List.of(
            new StructureCheck(),
            new SafetyCheck(),
            new LevelCheck(estimator, level.tolerance(), level.maxUnlisted()),
            new SimilarityCheck(lessons)));
  }
}
