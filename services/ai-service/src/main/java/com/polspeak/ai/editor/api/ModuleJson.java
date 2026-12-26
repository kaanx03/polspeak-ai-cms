package com.polspeak.ai.editor.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.polspeak.ai.api.model.ChoiceBlankDto;
import com.polspeak.ai.api.model.FillInBlankModuleDto;
import com.polspeak.ai.api.model.InlineChoiceModuleDto;
import com.polspeak.ai.api.model.InlineChoiceSentenceDto;
import com.polspeak.ai.api.model.MatchingModuleDto;
import com.polspeak.ai.api.model.MatchingPairDto;
import com.polspeak.ai.api.model.QuizModuleDto;
import com.polspeak.ai.api.model.QuizOptionDto;
import com.polspeak.ai.api.model.SectionModuleDto;
import com.polspeak.ai.api.model.TextBlankDto;
import com.polspeak.ai.api.model.TextModuleDto;
import com.polspeak.ai.api.model.TrueFalseModuleDto;
import com.polspeak.ai.api.model.TrueFalseStatementDto;
import com.polspeak.ai.api.model.VocabularyItemDto;
import com.polspeak.ai.api.model.VocabularyModuleDto;
import java.util.List;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** A field that a module does not have is left out: the contract does not allow null there. */
@Configuration(proxyBeanMethods = false)
class ModuleJson {

  @JsonInclude(JsonInclude.Include.NON_NULL)
  private interface WithoutNulls {}

  @Bean
  JsonMapperBuilderCustomizer modulesWithoutNulls() {
    List<Class<?>> types =
        List.of(
            SectionModuleDto.class,
            TextModuleDto.class,
            FillInBlankModuleDto.class,
            TextBlankDto.class,
            InlineChoiceModuleDto.class,
            InlineChoiceSentenceDto.class,
            ChoiceBlankDto.class,
            QuizModuleDto.class,
            QuizOptionDto.class,
            TrueFalseModuleDto.class,
            TrueFalseStatementDto.class,
            MatchingModuleDto.class,
            MatchingPairDto.class,
            VocabularyModuleDto.class,
            VocabularyItemDto.class);
    return builder -> types.forEach(type -> builder.addMixIn(type, WithoutNulls.class));
  }
}
