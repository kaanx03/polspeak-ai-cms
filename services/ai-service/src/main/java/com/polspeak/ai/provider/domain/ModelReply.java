package com.polspeak.ai.provider.domain;

import com.polspeak.ai.module.domain.LessonContent;

/**
 * The answer of a model and the tokens it used.
 *
 * @param model the model that wrote the answer, which can be the fallback
 */
public record ModelReply(
    String model, LessonContent content, long inputTokens, long outputTokens) {}
