package com.polspeak.ai.editor.application;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.quality.domain.Draft;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Makes a module easier or harder, or simplifies it to a level. */
@Service
public class RewriteModuleUseCase {

  private final AskForModuleUseCase ask;
  private final AiProperties properties;

  RewriteModuleUseCase(AskForModuleUseCase ask, AiProperties properties) {
    this.ask = ask;
    this.properties = properties;
  }

  /**
   * Rewrites a module.
   *
   * @param level the level of the module for easier and harder, the wanted one for simplify
   */
  public AskForModuleUseCase.Suggestion rewrite(
      UUID teacher, LessonPrompt.Task task, CefrLevel level, LessonModule current) {
    CefrLevel target =
        switch (task) {
          case EASIER -> CefrLevel.ofRank(level.rank() - 1);
          case HARDER -> CefrLevel.ofRank(level.rank() + 1);
          case SIMPLIFY, LESSON, FROM_TEXT, REGENERATE -> level;
        };
    var prompt =
        LessonPrompt.block(
            task, level, current.moduleType(), null, current, properties.call().blockTokens());
    var suggestion =
        ask.ask(teacher, prompt, new Draft(List.of(), target, List.of(current.moduleType())));
    return new AskForModuleUseCase.Suggestion(
        suggestion.module().withId(current.id()).keepingFilesOf(current), suggestion.estimate());
  }
}
