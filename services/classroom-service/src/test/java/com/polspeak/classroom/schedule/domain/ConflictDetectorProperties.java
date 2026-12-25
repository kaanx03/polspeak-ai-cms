package com.polspeak.classroom.schedule.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

class ConflictDetectorProperties {

  @Property
  void findsTheSamePairsAsComparingEveryLessonWithEveryOther(
      @ForAll("spans") List<ConflictDetector.Span<Integer>> spans) {
    var expected = new HashSet<Set<Integer>>();
    for (int i = 0; i < spans.size(); i++) {
      for (int j = i + 1; j < spans.size(); j++) {
        var a = spans.get(i);
        var b = spans.get(j);
        if (a.start().isBefore(b.end()) && b.start().isBefore(a.end())) {
          expected.add(Set.of(a.item(), b.item()));
        }
      }
    }

    var found = ConflictDetector.find(spans);

    assertThat(pairs(found)).isEqualTo(expected);
    assertThat(found).hasSameSizeAs(expected);
  }

  @Property
  void theOrderOfTheLessonsDoesNotMatter(
      @ForAll("spans") List<ConflictDetector.Span<Integer>> spans, @ForAll long seed) {
    var shuffled = new ArrayList<>(spans);
    Collections.shuffle(shuffled, new Random(seed));

    assertThat(pairs(ConflictDetector.find(shuffled)))
        .isEqualTo(pairs(ConflictDetector.find(spans)));
  }

  private static Set<Set<Integer>> pairs(List<ConflictDetector.Conflict<Integer>> conflicts) {
    var pairs = new HashSet<Set<Integer>>();
    conflicts.forEach(c -> pairs.add(Set.of(c.first(), c.second())));
    return pairs;
  }

  /** Short spans in a narrow window, so that overlaps and touching ends are common. */
  @Provide
  Arbitrary<List<ConflictDetector.Span<Integer>>> spans() {
    Arbitrary<long[]> times =
        Combinators.combine(Arbitraries.longs().between(0, 40), Arbitraries.longs().between(1, 8))
            .as((start, length) -> new long[] {start, length});
    return times
        .list()
        .ofMaxSize(30)
        .map(
            list -> {
              var spans = new ArrayList<ConflictDetector.Span<Integer>>();
              for (long[] t : list) {
                spans.add(
                    new ConflictDetector.Span<>(
                        spans.size(),
                        Instant.ofEpochSecond(t[0] * 900),
                        Instant.ofEpochSecond((t[0] + t[1]) * 900)));
              }
              return spans;
            });
  }
}
