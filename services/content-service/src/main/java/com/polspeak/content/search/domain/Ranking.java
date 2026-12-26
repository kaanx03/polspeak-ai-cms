package com.polspeak.content.search.domain;

/**
 * Settings of the BM25 ranking.
 *
 * @param k1 how much a repeated word still adds
 * @param b how much long lessons are held back, from 0 to 1
 * @param titleWeight how many times a word of the title counts
 */
public record Ranking(double k1, double b, int titleWeight) {

  public static final Ranking DEFAULT = new Ranking(1.2, 0.75, 3);

  public Ranking {
    if (k1 < 0 || b < 0 || b > 1 || titleWeight < 1) {
      throw new IllegalArgumentException("This ranking is not possible.");
    }
  }
}
