package com.polspeak.ai.provider.domain;

import com.polspeak.ai.module.domain.LessonContent;

/** The answer of a model and the tokens it used. */
public record ModelReply(LessonContent content, long inputTokens, long outputTokens) {}
