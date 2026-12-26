package com.polspeak.ai.generation.domain;

import org.jspecify.annotations.Nullable;

/** A curriculum topic of content-service. */
public record Topic(String title, @Nullable String category, @Nullable String description) {}
