package com.polspeak.content.lesson.domain.module;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/** The words that students read in a lesson, without addresses and names of files. */
public final class LessonText {

  private LessonText() {}

  /** The sentences of the blocks with the right answers in place. */
  public static List<String> sentences(List<LessonModule> modules) {
    return modules.stream().flatMap(m -> sentences(m).stream()).toList();
  }

  /** The headings of the blocks. */
  public static List<String> headings(List<LessonModule> modules) {
    return modules.stream()
        .map(LessonText::heading)
        .filter(Objects::nonNull)
        .filter(h -> !h.isBlank())
        .toList();
  }

  /** All words of a block that a teacher can write, also wrong options. */
  public static List<String> all(LessonModule module) {
    Stream<String> options =
        switch (module) {
          case FillInBlankModule m -> m.blanks().stream().flatMap(b -> b.alternatives().stream());
          case InlineChoiceModule m ->
              m.sentences().stream()
                  .flatMap(s -> s.blanks().stream())
                  .flatMap(b -> b.options().stream());
          case QuizModule m ->
              m.options().stream()
                  .filter(o -> !Boolean.TRUE.equals(o.correct()))
                  .flatMap(o -> line(o.text()));
          case ImageChoiceModule m -> m.items().stream().flatMap(i -> i.options().stream());
          default -> Stream.empty();
        };
    return Stream.of(headings(List.of(module)).stream(), sentences(module).stream(), options)
        .flatMap(Function.identity())
        .toList();
  }

  private static @Nullable String heading(LessonModule module) {
    return switch (module) {
      case SectionModule m -> m.title();
      case InlineChoiceModule m -> m.title();
      case TrueFalseModule m -> m.title();
      case VocabularyModule m -> m.title();
      case ImageChoiceModule m -> m.title();
      case YoutubeModule m -> m.title();
      default -> null;
    };
  }

  private static List<String> sentences(LessonModule module) {
    Stream<String> found =
        switch (module) {
          case TextModule m -> line(m.text());
          case FillInBlankModule m ->
              line(
                  fill(
                      m.text(),
                      m.blanks(),
                      FillInBlankModule.Blank::id,
                      FillInBlankModule.Blank::answer));
          case InlineChoiceModule m ->
              m.sentences().stream()
                  .flatMap(s ->
                      line(
                          fill(
                              s.text(),
                              s.blanks(),
                              InlineChoiceModule.Blank::id,
                              InlineChoiceModule.Blank::correctOption)));
          case QuizModule m ->
              Stream.concat(
                  line(m.question()),
                  m.options().stream()
                      .filter(o -> Boolean.TRUE.equals(o.correct()))
                      .flatMap(o -> line(o.text())));
          case TrueFalseModule m -> m.statements().stream().flatMap(s -> line(s.statement()));
          case MatchingModule m -> m.pairs().stream().flatMap(p -> line(p.left(), p.right()));
          case VocabularyModule m ->
              m.items().stream().flatMap(i -> line(i.word(), i.definition()));
          case ImageChoiceModule m -> m.items().stream().flatMap(i -> line(i.correctOption()));
          case ImageModule m -> m.items().stream().flatMap(i -> line(i.caption()));
          case AudioModule m -> m.items().stream().flatMap(i -> line(i.title()));
          default -> Stream.empty();
        };
    return found.toList();
  }

  private static <T> @Nullable String fill(
      @Nullable String text,
      List<T> blanks,
      Function<T, String> id,
      Function<T, @Nullable String> answer) {
    if (text == null) {
      return null;
    }
    String filled = text;
    for (T blank : blanks) {
      filled =
          filled.replace(
              "{{" + id.apply(blank) + "}}", Objects.requireNonNullElse(answer.apply(blank), ""));
    }
    return filled;
  }

  /** The given parts in one line, or nothing if all are empty. */
  private static Stream<String> line(@Nullable String... parts) {
    String line =
        String.join(
            " ", Stream.of(parts).filter(Objects::nonNull).filter(p -> !p.isBlank()).toList());
    return line.isEmpty() ? Stream.empty() : Stream.of(line);
  }
}
