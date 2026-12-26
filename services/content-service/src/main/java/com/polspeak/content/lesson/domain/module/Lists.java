package com.polspeak.content.lesson.domain.module;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Modules never hold a missing list or a missing entry. */
final class Lists {

  private Lists() {}

  static <T> List<T> copy(@Nullable List<T> list) {
    return list == null ? List.of() : list.stream().filter(Objects::nonNull).toList();
  }
}
