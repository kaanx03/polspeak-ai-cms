package com.polspeak.ai.generation.domain;

/** A part of an existing lesson, and how well it fits the new one. */
public record Excerpt(String title, String text, double score) {}
