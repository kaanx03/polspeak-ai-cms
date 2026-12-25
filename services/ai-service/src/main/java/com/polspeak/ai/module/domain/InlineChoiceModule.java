package com.polspeak.ai.module.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

/** Sentences with gaps to choose the answer for. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record InlineChoiceModule(String id, @Nullable String title, List<Sentence> sentences)
    implements LessonModule {

  /** One sentence with its gaps. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Sentence(String id, @Nullable String text, List<Choice> blanks) {

    public Sentence {
      blanks = Texts.items(blanks);
    }
  }

  /** The options of one gap. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Choice(
      String id,
      List<String> options,
      @JsonProperty("correct_option") @Nullable String correctOption) {

    public Choice {
      options = Texts.items(options);
    }

    private Choice repaired() {
      return new Choice(
          id,
          Texts.distinct(
              options.stream().map(o -> String.valueOf(Texts.tidy(o))).toList(),
              o -> o,
              (first, _) -> first),
          Texts.tidy(correctOption));
    }

    private Optional<String> problem() {
      if (options.size() < 2 || options.stream().anyMatch(Texts::blank)) {
        return Optional.of("A choice needs at least two options.");
      }
      if (Texts.repeats(options, o -> o)) {
        return Optional.of("A choice repeats an option.");
      }
      boolean listed =
          !Texts.blank(correctOption)
              && options.stream().anyMatch(o -> Texts.key(o).equals(Texts.key(correctOption)));
      return listed
          ? Optional.empty()
          : Optional.of("The correct answer of a choice is not among its options.");
    }
  }

  public InlineChoiceModule {
    sentences = Texts.items(sentences);
  }

  @Override
  public ModuleType moduleType() {
    return ModuleType.INLINE_CHOICE;
  }

  @Override
  public Optional<String> structureProblem() {
    if (sentences.isEmpty()) {
      return Optional.of("A choice exercise has no sentences.");
    }
    if (sentences.stream()
        .anyMatch(
            s -> s.blanks().isEmpty() || !Texts.hasPlaceholders(s.text(), s.blanks().size()))) {
      return Optional.of("The gaps of a sentence do not match its choices.");
    }
    return sentences.stream()
        .flatMap(s -> s.blanks().stream())
        .flatMap(c -> c.problem().stream())
        .findFirst();
  }

  @Override
  public LessonModule repaired() {
    return new InlineChoiceModule(
        id,
        Texts.tidy(title),
        sentences.stream()
            .map(s ->
                new Sentence(
                    s.id(),
                    Texts.tidy(s.text()),
                    s.blanks().stream().map(Choice::repaired).toList()))
            .toList());
  }

  @Override
  public List<String> visibleText() {
    var all = new ArrayList<>(Texts.present(title));
    sentences.forEach(s -> {
      all.addAll(Texts.present(s.text()));
      s.blanks().forEach(c -> all.addAll(c.options()));
    });
    return all;
  }

  @Override
  public List<String> filledText() {
    return sentences.stream()
        .map(s -> Texts.fill(s.text(), s.blanks().stream().map(Choice::correctOption).toList()))
        .toList();
  }

  @Override
  public LessonModule withId(String newId) {
    return new InlineChoiceModule(
        newId,
        title,
        IntStream.range(0, sentences.size())
            .mapToObj(i -> {
              Sentence s = sentences.get(i);
              return new Sentence(
                  String.valueOf(i + 1),
                  s.text(),
                  IntStream.range(0, s.blanks().size())
                      .mapToObj(j ->
                          new Choice(
                              (i + 1) + "-" + (j + 1),
                              s.blanks().get(j).options(),
                              s.blanks().get(j).correctOption()))
                      .toList());
            })
            .toList());
  }
}
