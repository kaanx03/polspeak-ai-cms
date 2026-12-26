package com.polspeak.content.lesson.application;

import java.util.List;

/** One page of lessons and how many there are altogether. */
public record LessonList(List<LessonDetails> items, int page, int size, long total) {}
