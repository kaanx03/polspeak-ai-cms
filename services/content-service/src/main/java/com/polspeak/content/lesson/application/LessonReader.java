package com.polspeak.content.lesson.application;

import java.util.Optional;
import java.util.UUID;

/** Reads single lessons, from a cache where possible. Says nothing about who may see them. */
public interface LessonReader {

  Optional<LessonSnapshot> find(UUID id);
}
