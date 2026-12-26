package com.polspeak.ai.generation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.Stream;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

/** The values are whole numbers, so that sums can be compared exactly. */
class KnapsackProperties {

  @RepeatedTest(1000)
  void theChoiceFitsAndIsTheBestOfAllCombinations(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<Knapsack.Item> items = items(random);
    int capacity = random.nextInt(61);

    var chosen = Knapsack.choose(items, capacity);

    assertThat(chosen).doesNotHaveDuplicates();
    assertThat(chosen.stream().mapToInt(i -> items.get(i).size()).sum())
        .isLessThanOrEqualTo(capacity);
    assertThat(value(items, chosen)).isEqualTo(bestOfAll(items, 0, capacity));
  }

  @RepeatedTest(1000)
  void itIsNeverWorseThanTakingTheBestWhileTheyFit(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<Knapsack.Item> items = items(random);
    int capacity = random.nextInt(61);

    double greedy = 0;
    int left = capacity;
    for (var item :
        items.stream()
            .sorted(Comparator.comparingDouble(Knapsack.Item::value).reversed())
            .toList()) {
      if (item.size() <= left) {
        left -= item.size();
        greedy += item.value();
      }
    }

    assertThat(value(items, Knapsack.choose(items, capacity))).isGreaterThanOrEqualTo(greedy);
  }

  @RepeatedTest(1000)
  void moreRoomNeverMakesItWorse(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<Knapsack.Item> items = items(random);
    int capacity = random.nextInt(61);

    assertThat(value(items, Knapsack.choose(items, capacity + 1)))
        .isGreaterThanOrEqualTo(value(items, Knapsack.choose(items, capacity)));
  }

  private static List<Knapsack.Item> items(SplittableRandom random) {
    return Stream.generate(() -> new Knapsack.Item(random.nextInt(21), random.nextInt(101)))
        .limit(random.nextInt(16))
        .toList();
  }

  private static double value(List<Knapsack.Item> items, List<Integer> chosen) {
    return chosen.stream().mapToDouble(i -> items.get(i).value()).sum();
  }

  /** Tries every combination of the items from a position on. */
  private static double bestOfAll(List<Knapsack.Item> items, int from, int capacity) {
    if (from == items.size()) {
      return 0;
    }
    double without = bestOfAll(items, from + 1, capacity);
    Knapsack.Item item = items.get(from);
    return item.size() > capacity
        ? without
        : Math.max(without, item.value() + bestOfAll(items, from + 1, capacity - item.size()));
  }
}
