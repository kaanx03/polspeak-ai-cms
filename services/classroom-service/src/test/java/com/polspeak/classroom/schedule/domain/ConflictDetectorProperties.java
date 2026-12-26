package com.polspeak.classroom.schedule.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.IntStream;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

class ConflictDetectorProperties {

  @RepeatedTest(1000)
  void findsTheSamePairsAsComparingEveryLessonWithEveryOther(RepetitionInfo info) {
    List<ConflictDetector.Span<Integer>> spans =
        spans(new SplittableRandom(info.getCurrentRepetition()));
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

  @RepeatedTest(1000)
  void theOrderOfTheLessonsDoesNotMatter(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<ConflictDetector.Span<Integer>> spans = spans(random);
    var shuffled = new ArrayList<>(spans);
    Collections.shuffle(shuffled, random);

    assertThat(pairs(ConflictDetector.find(shuffled)))
        .isEqualTo(pairs(ConflictDetector.find(spans)));
  }

  private static Set<Set<Integer>> pairs(List<ConflictDetector.Conflict<Integer>> conflicts) {
    var pairs = new HashSet<Set<Integer>>();
    conflicts.forEach(c -> pairs.add(Set.of(c.first(), c.second())));
    return pairs;
  }

  /** Short spans in a narrow window, so that overlaps and touching ends are common. */
  private static List<ConflictDetector.Span<Integer>> spans(SplittableRandom random) {
    return IntStream.range(0, random.nextInt(31))
        .mapToObj(i -> {
          long start = random.nextInt(41);
          long end = start + random.nextInt(1, 9);
          return new ConflictDetector.Span<>(
              i, Instant.ofEpochSecond(start * 900), Instant.ofEpochSecond(end * 900));
        })
        .toList();
  }
}
