package com.polspeak.ai.generation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class KnapsackTest {

  private static final List<Knapsack.Item> ITEMS =
      List.of(
          new Knapsack.Item(6, 10),
          new Knapsack.Item(5, 7),
          new Knapsack.Item(5, 7),
          new Knapsack.Item(2, 1));

  @Test
  void twoMiddleItemsBeatTheBestSingleOne() {
    assertThat(Knapsack.choose(ITEMS, 10)).containsExactly(1, 2);
    assertThat(Knapsack.table(ITEMS, 10)[4]).containsExactly(0, 0, 1, 1, 1, 7, 10, 10, 11, 11, 14);
  }

  @Test
  void packsExcerptsWithinTheTokensAndPutsTheBestFirst() {
    var packer = new ContextPacker(3, 500);
    var large = new Excerpt("", "x".repeat(900), 10); // 6 units of 50 tokens
    var middle = new Excerpt("", "y".repeat(750), 6);
    var better = new Excerpt("", "z".repeat(701), 7); // rounded up to 5 units
    var tooMany = new Excerpt("", "w", 5);

    assertThat(packer.pack(List.of(large, middle, better, tooMany)))
        .containsExactly(better, middle);
    assertThat(packer.pack(List.of())).isEmpty();
  }
}
