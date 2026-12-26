package com.polspeak.content.search.application;

import com.polspeak.content.lesson.application.LessonSnapshot;

/** A lesson that has something to do with a text, and how much. */
public record RelatedLesson(LessonSnapshot lesson, double score) {}
