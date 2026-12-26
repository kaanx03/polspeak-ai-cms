package com.polspeak.ai.provider.domain;

import com.polspeak.ai.budget.domain.TokenCost;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.module.domain.ModuleType;
import java.util.List;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * Everything a model is told. It holds no ids of accounts or lessons and no names of people with an
 * account; contact details are removed from the teacher's words.
 *
 * @param attempt 1 for the first try
 * @param problem why the previous try was rejected
 */
public record LessonPrompt(
    Task task,
    CefrLevel level,
    List<ModuleType> moduleTypes,
    String topic,
    List<String> context,
    @Nullable String note,
    @Nullable String sourceText,
    @Nullable LessonModule module,
    @Nullable String problem,
    int attempt,
    int maxOutputTokens) {

  /** What the model is asked to do. */
  public enum Task {
    LESSON,
    FROM_TEXT,
    REGENERATE,
    EASIER,
    HARDER,
    SIMPLIFY
  }

  /** Room for the instructions and the JSON schema that an adapter puts around the facts. */
  private static final int INSTRUCTION_TOKENS = 1_500;

  private static final int CHARACTERS_PER_TOKEN = 3;

  public LessonPrompt {
    moduleTypes = List.copyOf(moduleTypes);
    context = context.stream().map(PersonalData::remove).toList();
    note = note == null ? null : PersonalData.remove(note);
    sourceText = sourceText == null ? null : PersonalData.remove(sourceText);
  }

  /** A whole lesson. */
  public static LessonPrompt lesson(
      CefrLevel level,
      List<ModuleType> moduleTypes,
      String topic,
      List<String> context,
      @Nullable String note,
      int maxOutputTokens) {
    return new LessonPrompt(
        Task.LESSON,
        level,
        moduleTypes,
        topic,
        context,
        note,
        null,
        null,
        null,
        1,
        maxOutputTokens);
  }

  /** One module, from a text or from an earlier module. */
  public static LessonPrompt block(
      Task task,
      CefrLevel level,
      ModuleType type,
      @Nullable String sourceText,
      @Nullable LessonModule module,
      int maxOutputTokens) {
    return new LessonPrompt(
        task,
        level,
        List.of(type),
        "",
        List.of(),
        null,
        sourceText,
        module == null ? null : module.withoutFiles().withId("module"),
        null,
        1,
        maxOutputTokens);
  }

  /** The prompt for another try after a rejected one. */
  public LessonPrompt again(int nextAttempt, @Nullable String why) {
    return new LessonPrompt(
        task,
        level,
        moduleTypes,
        topic,
        context,
        note,
        sourceText,
        module,
        why,
        nextAttempt,
        maxOutputTokens);
  }

  /** An upper estimate of the size of the prompt. */
  public int estimatedInputTokens() {
    Stream<String> facts =
        Stream.of(
                Stream.of(topic),
                context.stream(),
                Stream.ofNullable(note),
                Stream.ofNullable(sourceText),
                Stream.ofNullable(problem),
                module == null ? Stream.<String>empty() : module.visibleText().stream())
            .flatMap(s -> s);
    return INSTRUCTION_TOKENS + facts.mapToInt(String::length).sum() / CHARACTERS_PER_TOKEN;
  }

  /** The most this call can cost. */
  public long largestCost(TokenCost cost) {
    return cost.of(estimatedInputTokens(), maxOutputTokens);
  }
}
