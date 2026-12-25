package com.polspeak.ai.provider.domain;

/** The model that writes lessons. The rest of the service knows only this interface. */
public interface LessonModel {

  String provider();

  String model();

  /**
   * Writes what the prompt asks for.
   *
   * @throws ProviderUnavailableException if there is no answer
   * @throws ModelOutputException if the answer cannot be used
   */
  ModelReply generate(LessonPrompt prompt);
}
