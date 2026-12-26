package com.polspeak.ai.provider.infrastructure;

import com.openai.errors.OpenAIException;
import com.openai.errors.OpenAIServiceException;
import com.polspeak.ai.AiProperties;
import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelOutputException;
import com.polspeak.ai.provider.domain.ModelReply;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.FinishReasonCategory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatModel.ResponseFormat;
import org.springframework.ai.openai.OpenAiChatOptions;
import tools.jackson.databind.json.JsonMapper;

/**
 * Asks a model at OpenRouter, which offers the models of many providers in the format of OpenAI.
 */
final class OpenRouterLessonModel implements LessonModel {

  private final AiProperties.OpenRouter settings;
  private final Duration timeout;
  private final LessonInstructions instructions;
  private final LessonSchema schema;
  private final OpenAiChatModel chat;

  OpenRouterLessonModel(AiProperties.OpenRouter settings, Duration timeout, JsonMapper json) {
    this.settings = settings;
    this.timeout = timeout;
    this.instructions = new LessonInstructions(json);
    this.schema = new LessonSchema(json);
    this.chat = OpenAiChatModel.builder().options(options().build()).build();
  }

  @Override
  public String provider() {
    return "openrouter";
  }

  @Override
  public String model() {
    return settings.model();
  }

  @Override
  public ModelReply generate(LessonPrompt prompt) {
    ChatResponse response = call(prompt);
    var result = response.getResult();
    if (result == null) {
      throw new ProviderUnavailableException("OpenRouter sent an answer without content.");
    }
    Usage usage = response.getMetadata().getUsage();
    long input = usage.getPromptTokens();
    long output = usage.getCompletionTokens();
    // Only a finished answer may be read; a cut-off one can look like a short lesson.
    FinishReasonCategory end = result.getMetadata().getFinishReasonCategory();
    if (end == FinishReasonCategory.FILTERED) {
      throw new ModelOutputException("The AI refused to write this.", input, output);
    }
    if (end == FinishReasonCategory.TRUNCATED) {
      throw new ModelOutputException("The answer was too long and was cut off.", input, output);
    }
    if (end != FinishReasonCategory.COMPLETED) {
      throw new ProviderUnavailableException(
          "OpenRouter ended the answer early: " + result.getMetadata().getFinishReason());
    }
    String answer = result.getOutput().getText();
    try {
      return new ModelReply(
          model(), schema.read(answer == null ? "" : answer, prompt.moduleTypes()), input, output);
    } catch (IllegalArgumentException e) {
      throw new ModelOutputException(
          "The answer did not have the shape of a lesson.", input, output);
    }
  }

  private ChatResponse call(LessonPrompt prompt) {
    var format =
        ResponseFormat.builder()
            .type(ResponseFormat.Type.JSON_SCHEMA)
            .jsonSchema(schema.of(prompt.moduleTypes()))
            .strict(true)
            .build();
    var options = options().maxTokens(prompt.maxOutputTokens()).responseFormat(format).build();
    try {
      return chat.call(
          new Prompt(
              List.of(
                  new SystemMessage(LessonInstructions.RULES),
                  new UserMessage(instructions.describe(prompt))),
              options));
    } catch (OpenAIServiceException e) {
      if (e.statusCode() == 403) {
        throw new ModelOutputException("The AI refused this request.", 0, 0);
      }
      // The text of the error may repeat parts of the prompt, so only the status is kept.
      throw new ProviderUnavailableException(explain(e.statusCode()));
    } catch (OpenAIException e) {
      throw new ProviderUnavailableException("OpenRouter gave no readable answer.", e);
    }
  }

  private static String explain(int status) {
    String reason =
        switch (status) {
          case 400 -> "it did not accept the request; check the model and its settings";
          case 401 -> "the key is not valid; check OPENROUTER_API_KEY";
          case 402 -> "the account has no credit left";
          case 404, 503 -> "no provider of this model supports the request now";
          case 429 -> "too many requests";
          default -> "it has a problem";
        };
    return "OpenRouter answered with " + status + ": " + reason + ".";
  }

  private OpenAiChatOptions.Builder options() {
    var extra = new LinkedHashMap<String, Object>();
    // Only providers that follow the JSON schema and, with "deny", do not keep the texts
    extra.put(
        "provider",
        Map.of("require_parameters", true, "data_collection", settings.dataCollection()));
    if (!settings.reasoningEffort().isBlank()) {
      extra.put("reasoning", Map.of("effort", settings.reasoningEffort()));
    }
    return OpenAiChatOptions.builder()
        .baseUrl(settings.baseUrl())
        .apiKey(settings.apiKey())
        .model(settings.model())
        .timeout(timeout)
        .maxRetries(0) // the generation job tries again, with pauses
        .extraBody(extra);
  }
}
