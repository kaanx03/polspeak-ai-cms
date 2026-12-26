package com.polspeak.content.lesson.domain.comparison;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The shortest way to change one list into another by removing and adding items. Follows E. W.
 * Myers, "An O(ND) difference algorithm and its variations" (1986): for each number of changes D it
 * keeps the furthest point on every diagonal, and a saved copy of these points for every D leads
 * back to the way that was taken.
 */
public final class MyersDiff {

  /** What happens to an item. */
  public enum Kind {
    KEPT,
    REMOVED,
    ADDED
  }

  /**
   * One step.
   *
   * @param oldIndex place in the old list; for an added item, the place before which it is added
   * @param newIndex place in the new list; for a removed item, the place where it is missing
   */
  public record Step(Kind kind, int oldIndex, int newIndex) {}

  private MyersDiff() {}

  /** The steps in order, or nothing if more than {@code limit} items change. */
  public static <T> Optional<List<Step>> between(List<T> before, List<T> after, int limit) {
    int largest = Math.min(limit, before.size() + after.size());
    // furthest[k + largest + 1] is the furthest x on the diagonal k = x - y
    int[] furthest = new int[2 * largest + 3];
    List<int[]> saved = new ArrayList<>();
    for (int d = 0; d <= largest; d++) {
      saved.add(Arrays.copyOfRange(furthest, largest + 1 - d - 1, largest + 1 + d + 2));
      for (int k = -d; k <= d; k += 2) {
        int at = k + largest + 1;
        boolean down = k == -d || (k != d && furthest[at - 1] < furthest[at + 1]);
        int x = down ? furthest[at + 1] : furthest[at - 1] + 1;
        while (x < before.size()
            && x - k < after.size()
            && before.get(x).equals(after.get(x - k))) {
          x++;
        }
        furthest[at] = x;
        if (x >= before.size() && x - k >= after.size()) {
          return Optional.of(walkBack(saved, before.size(), after.size()));
        }
      }
    }
    return Optional.empty();
  }

  private static List<Step> walkBack(List<int[]> saved, int oldSize, int newSize) {
    List<Step> steps = new ArrayList<>();
    int x = oldSize;
    int y = newSize;
    for (int d = saved.size() - 1; d >= 0; d--) {
      int[] furthest = saved.get(d);
      int k = x - y;
      int at = k + d + 1;
      boolean down = k == -d || (k != d && furthest[at - 1] < furthest[at + 1]);
      int fromX = d == 0 ? 0 : down ? furthest[at + 1] : furthest[at - 1];
      int fromY = d == 0 ? 0 : fromX - (down ? k + 1 : k - 1);
      while (x > fromX && y > fromY) {
        x--;
        y--;
        steps.add(new Step(Kind.KEPT, x, y));
      }
      if (d > 0) {
        steps.add(new Step(down ? Kind.ADDED : Kind.REMOVED, fromX, fromY));
        x = fromX;
        y = fromY;
      }
    }
    return steps.reversed();
  }
}
