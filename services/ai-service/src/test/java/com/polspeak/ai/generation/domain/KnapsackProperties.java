package com.polspeak.ai.generation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;

/** The values are whole numbers, so that sums can be compared exactly. */
class KnapsackProperties {

  @Property(tries = 300)
  void theChoiceFitsAndIsTheBestOfAllCombinations(
      @ForAll("items") List<Knapsack.Item> items, @ForAll @IntRange(max = 60) int capacity) {
    var chosen = Knapsack.choose(items, capacity);

    assertThat(chosen).doesNotHaveDuplicates();
    assertThat(chosen.stream().mapToInt(i -> items.get(i).size()).sum())
        .isLessThanOrEqualTo(capacity);
    assertThat(value(items, chosen)).isEqualTo(bestOfAll(items, capacity));
  }

  @Property(tries = 300)
  void itIsNeverWorseThanTakingTheBestWhileTheyFit(
      @ForAll("items") List<Knapsack.Item> items, @ForAll @IntRange(max = 60) int capacity) {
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

  @Property(tries = 300)
  void moreRoomNeverMakesItWorse(
      @ForAll("items") List<Knapsack.Item> items, @ForAll @IntRange(max = 60) int capacity) {
    assertThat(value(items, Knapsack.choose(items, capacity + 1)))
        .isGreaterThanOrEqualTo(value(items, Knapsack.choose(items, capacity)));
  }

  @Provide
  Arbitrary<List<Knapsack.Item>> items() {
    return Combinators.combine(
            Arbitraries.integers().between(0, 20), Arbitraries.integers().between(0, 100))
        .as((size, value) -> new Knapsack.Item(size, value))
        .list()
        .ofMaxSize(12);
  }

  private static double value(List<Knapsack.Item> items, List<Integer> chosen) {
    return chosen.stream().mapToDouble(i -> items.get(i).value()).sum();
  }

  private static double bestOfAll(List<Knapsack.Item> items, int capacity) {
    double best = 0;
    for (int set = 0; set < 1 << items.size(); set++) {
      int combination = set;
      var chosen =
          IntStream.range(0, items.size())
              .filter(i -> (combination & 1 << i) != 0)
              .boxed()
              .toList();
      if (chosen.stream().mapToInt(i -> items.get(i).size()).sum() <= capacity) {
        best = Math.max(best, value(items, chosen));
      }
    }
    return best;
  }
}
