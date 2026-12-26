package com.polspeak.ai.module.domain;

/** A level of the Common European Framework. A1 counts as 1 and C2 as 6. */
public enum CefrLevel {
  A1(1),
  A2(2),
  B1(3),
  B2(4),
  C1(5),
  C2(6);

  private final int rank;

  CefrLevel(int rank) {
    this.rank = rank;
  }

  public int rank() {
    return rank;
  }

  /** The level with this number; numbers outside 1 to 6 give the nearest level. */
  public static CefrLevel ofRank(int rank) {
    int wanted = Math.clamp(rank, A1.rank, C2.rank);
    for (CefrLevel level : values()) {
      if (level.rank == wanted) {
        return level;
      }
    }
    throw new IllegalStateException("No level " + wanted);
  }
}
