package com.polspeak.content.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.polspeak.content.curriculum.domain.TopicOrder.Entry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.jqwik.api.Example;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class TopicOrderTest {

  /** 1 To be; 2 Present simple; 3 Food words; 4 Past simple; 5 Present perfect. */
  private static final List<Entry> TOPICS =
      List.of(topic(5, 1, 4), topic(3), topic(4, 2), topic(1), topic(2, 1));

  @Example
  void sortsByPrerequisitesThenByPlace() {
    assertThat(TopicOrder.of(TOPICS).ids()).isEqualTo(ids(1, 2, 3, 4, 5));
  }

  @Example
  void suggestsTheFirstTopicWhosePrerequisitesAreCovered() {
    var order = TopicOrder.of(TOPICS);

    assertThat(order.next(Set.copyOf(ids(1, 3)))).contains(id(2));
    assertThat(order.next(Set.of())).contains(id(1));
    assertThat(order.next(Set.copyOf(ids(1, 2, 3, 4, 5)))).isEmpty();
  }

  @Example
  void showsTheCircle() {
    List<Entry> broken = new ArrayList<>(TOPICS);
    broken.set(3, topic(1, 5));

    assertThatThrownBy(() -> TopicOrder.of(broken))
        .isInstanceOfSatisfying(
            TopicCircleException.class, e -> assertThat(e.circle()).isEqualTo(ids(1, 5, 4, 2, 1)));
    assertThatThrownBy(() -> TopicOrder.of(List.of(topic(1, 1))))
        .isInstanceOfSatisfying(
            TopicCircleException.class, e -> assertThat(e.circle()).isEqualTo(ids(1, 1)));
  }

  @Property(tries = 500)
  void anOrderExistsExactlyWhenThereIsNoCircle(
      @ForAll @IntRange(max = 9) int size,
      @ForAll @IntRange(max = 12) int links,
      @ForAll long seed) {
    var random = new Random(seed);
    Map<Integer, Set<Integer>> needs = new HashMap<>();
    IntStream.range(0, size).forEach(i -> needs.put(i, new HashSet<>()));
    for (int i = 0; i < links && size > 0; i++) {
      needs.get(random.nextInt(size)).add(random.nextInt(size));
    }
    List<Entry> topics =
        new ArrayList<>(
            needs.entrySet().stream()
                .map(e ->
                    new Entry(
                        id(e.getKey()),
                        List.of(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1).get(e.getKey() % 3),
                        e.getKey() % 2,
                        e.getValue().stream().map(TopicOrderTest::id).collect(Collectors.toSet())))
                .toList());

    if (needs.keySet().stream().anyMatch(t -> reaches(needs, t, t, new HashSet<>()))) {
      assertThatThrownBy(() -> TopicOrder.of(topics))
          .isInstanceOfSatisfying(
              TopicCircleException.class,
              e -> {
                assertThat(e.circle().getFirst()).isEqualTo(e.circle().getLast());
                for (int i = 0; i + 1 < e.circle().size(); i++) {
                  UUID topic = e.circle().get(i);
                  UUID next = e.circle().get(i + 1);
                  assertThat(topics)
                      .anyMatch(t -> t.id().equals(topic) && t.prerequisites().contains(next));
                }
              });
      return;
    }
    List<UUID> order = TopicOrder.of(topics).ids();
    assertThat(order).hasSize(size);
    for (Entry topic : topics) {
      assertThat(topic.prerequisites()).allMatch(p -> order.indexOf(p) < order.indexOf(topic.id()));
    }
    Collections.shuffle(topics, random);
    assertThat(TopicOrder.of(topics).ids()).isEqualTo(order);
  }

  /** Depth-first search. */
  private static boolean reaches(
      Map<Integer, Set<Integer>> needs, int from, int target, Set<Integer> seen) {
    return needs.get(from).stream()
        .anyMatch(n -> n == target || (seen.add(n) && reaches(needs, n, target, seen)));
  }

  private static Entry topic(int number, Integer... needs) {
    return new Entry(
        id(number),
        CefrLevel.A1,
        number,
        Stream.of(needs).map(TopicOrderTest::id).collect(Collectors.toSet()));
  }

  private static UUID id(int number) {
    return new UUID(0, number);
  }

  private static List<UUID> ids(int... numbers) {
    return IntStream.of(numbers).mapToObj(TopicOrderTest::id).toList();
  }
}
