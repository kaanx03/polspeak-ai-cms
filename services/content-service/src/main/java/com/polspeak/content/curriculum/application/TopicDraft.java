package com.polspeak.content.curriculum.application;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.curriculum.domain.TopicCategory;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The fields of a new or changed topic. On a change, {@code null} keeps the value. */
public record TopicDraft(
    @Nullable CefrLevel level,
    @Nullable TopicCategory category,
    @Nullable String title,
    @Nullable String description,
    @Nullable Integer position,
    @Nullable Set<UUID> prerequisites) {}
