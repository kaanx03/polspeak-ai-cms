package com.polspeak.ai.editor.application;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.quality.domain.Draft;
import com.polspeak.common.web.ProblemException;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Writes an exercise from a text, or writes one again. */
@Service
public class CreateBlockUseCase {

  private final AskForModuleUseCase ask;
  private final AiProperties properties;

  CreateBlockUseCase(AskForModuleUseCase ask, AiProperties properties) {
    this.ask = ask;
    this.properties = properties;
  }

  /** A module written from a text. */
  public AskForModuleUseCase.Suggestion create(
      UUID teacher,
      CefrLevel level,
      ModuleType type,
      boolean fromText,
      @Nullable String sourceText,
      @Nullable LessonModule current) {
    if (fromText) {
      if (sourceText == null || sourceText.isBlank()) {
        throw invalid("Give the text to write the exercise from.");
      }
      return ask(teacher, LessonPrompt.Task.FROM_TEXT, level, type, sourceText, null);
    }
    if (current == null || current.moduleType() != type) {
      throw invalid("Give the module to generate again, of the chosen kind.");
    }
    var suggestion = ask(teacher, LessonPrompt.Task.REGENERATE, level, type, null, current);
    return new AskForModuleUseCase.Suggestion(
        suggestion.module().withId(current.id()).keepingFilesOf(current), suggestion.estimate());
  }

  private AskForModuleUseCase.Suggestion ask(
      UUID teacher,
      LessonPrompt.Task task,
      CefrLevel level,
      ModuleType type,
      @Nullable String sourceText,
      @Nullable LessonModule current) {
    var prompt =
        LessonPrompt.block(task, level, type, sourceText, current, properties.call().blockTokens());
    return ask.ask(teacher, prompt, new Draft(List.of(), level, List.of(type)));
  }

  private static ProblemException invalid(String detail) {
    return new ProblemException(HttpStatus.UNPROCESSABLE_CONTENT, detail);
  }
}
