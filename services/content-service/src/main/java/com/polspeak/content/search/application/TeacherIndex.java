package com.polspeak.content.search.application;

import com.polspeak.content.lesson.application.LessonSnapshot;
import com.polspeak.content.lesson.domain.module.LessonText;
import com.polspeak.content.search.domain.DuplicateIndex;
import com.polspeak.content.search.domain.Hit;
import com.polspeak.content.search.domain.Ranking;
import com.polspeak.content.search.domain.SearchIndex;
import com.polspeak.content.search.domain.Words;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/** The lessons of one teacher. Separate indexes keep the words of others out of the ranking. */
final class TeacherIndex {

  private final SearchIndex search = new SearchIndex(Ranking.DEFAULT);
  private final DuplicateIndex duplicates;

  TeacherIndex(double duplicateFrom) {
    duplicates = new DuplicateIndex(duplicateFrom);
  }

  synchronized void put(LessonSnapshot lesson) {
    List<String> sentences = LessonText.sentences(lesson.modules());
    List<String> text =
        Stream.of(List.of(lesson.description()), LessonText.headings(lesson.modules()), sentences)
            .flatMap(List::stream)
            .toList();
    search.put(lesson.id(), Words.terms(lesson.title()), Words.terms(String.join("\n", text)));
    duplicates.put(lesson.id(), Words.of(String.join("\n", sentences)));
  }

  synchronized void remove(UUID lessonId) {
    search.remove(lessonId);
    duplicates.remove(lessonId);
  }

  synchronized List<Hit> search(String text, int limit) {
    return search.search(Words.terms(text), limit);
  }

  synchronized List<Hit> duplicatesOf(String text) {
    return duplicates.find(Words.of(text));
  }
}
