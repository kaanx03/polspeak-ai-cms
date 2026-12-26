package com.polspeak.content.search.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Sets of three-word sequences. Texts that share many of them say nearly the same. */
final class Shingles {

  private static final int WORDS = 3;

  private Shingles() {}

  static Set<String> of(List<String> words) {
    Set<String> shingles = new HashSet<>();
    for (int i = 0; i + WORDS <= words.size(); i++) {
      shingles.add(String.join(" ", words.subList(i, i + WORDS)));
    }
    return shingles;
  }

  /** The shared part of both sets, from 0 to 1. Two empty sets share nothing. */
  static double similarity(Set<?> one, Set<?> other) {
    long shared = one.stream().filter(other::contains).count();
    long all = one.size() + other.size() - shared;
    return all == 0 ? 0 : (double) shared / all;
  }
}
