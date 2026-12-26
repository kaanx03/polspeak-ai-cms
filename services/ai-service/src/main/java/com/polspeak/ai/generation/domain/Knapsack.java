package com.polspeak.ai.generation.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Chooses the items with the highest total value that fit into a capacity, each at most once. The
 * table holds the best value for the first {@code i} items and each capacity; walking back through
 * it shows which items were taken.
 */
final class Knapsack {

  /** An item with its size in whole units. */
  record Item(int size, double value) {}

  private Knapsack() {}

  /** The positions of the chosen items, in rising order. */
  static List<Integer> choose(List<Item> items, int capacity) {
    double[][] best = table(items, capacity);
    List<Integer> chosen = new ArrayList<>();
    int left = capacity;
    for (int i = items.size(); i > 0; i--) {
      if (best[i][left] > best[i - 1][left]) {
        chosen.add(i - 1);
        left -= items.get(i - 1).size();
      }
    }
    return chosen.reversed();
  }

  static double[][] table(List<Item> items, int capacity) {
    double[][] best = new double[items.size() + 1][capacity + 1];
    for (int i = 1; i <= items.size(); i++) {
      Item item = items.get(i - 1);
      for (int c = 0; c <= capacity; c++) {
        double without = best[i - 1][c];
        best[i][c] =
            item.size() > c
                ? without
                : Math.max(without, best[i - 1][c - item.size()] + item.value());
      }
    }
    return best;
  }
}
