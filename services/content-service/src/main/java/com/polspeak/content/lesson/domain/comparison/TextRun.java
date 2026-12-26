package com.polspeak.content.lesson.domain.comparison;

/** Words next to each other that all stayed, were removed or were added. */
public record TextRun(MyersDiff.Kind kind, String text) {}
