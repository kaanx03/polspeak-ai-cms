package com.polspeak.content.search.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Measures the ranking with invented lessons and queries, labelled with the lessons that fit. */
class SearchQualityTest {

  record LabelledLesson(String key, String title, String text) {}

  record LabelledQuery(String query, List<String> relevant) {}

  record Labels(List<LabelledLesson> lessons, List<LabelledQuery> queries) {}

  private final Labels labels = load();

  @Test
  void theFirstResultsFit() {
    var index = new SearchIndex(Ranking.DEFAULT);
    IntStream.range(0, labels.lessons().size())
        .forEach(i -> {
          LabelledLesson lesson = labels.lessons().get(i);
          index.put(new UUID(0, i), Words.terms(lesson.title()), Words.terms(lesson.text()));
        });

    double reciprocalRanks = 0;
    double recalls = 0;
    for (LabelledQuery query : labels.queries()) {
      List<String> found =
          index.search(Words.terms(query.query()), 5).stream()
              .map(hit -> labels.lessons().get((int) hit.lessonId().getLeastSignificantBits()))
              .map(LabelledLesson::key)
              .toList();
      int first =
          IntStream.range(0, found.size())
              .filter(i -> query.relevant().contains(found.get(i)))
              .findFirst()
              .orElse(-1);
      reciprocalRanks += first < 0 ? 0 : 1.0 / (first + 1);
      recalls +=
          (double) query.relevant().stream().filter(found::contains).count()
              / query.relevant().size();
    }
    int queries = labels.queries().size();
    System.out.printf(
        "Search quality: MRR %.3f, recall@5 %.3f, %d queries%n",
        reciprocalRanks / queries, recalls / queries, queries);

    assertThat(reciprocalRanks / queries).as("mean reciprocal rank").isGreaterThan(0.9);
    assertThat(recalls / queries).as("recall in the first 5").isGreaterThan(0.85);
  }

  private static Labels load() {
    try (var in = SearchQualityTest.class.getResourceAsStream("/search/labelled-queries.json")) {
      return JsonMapper.shared().readValue(in, Labels.class);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
