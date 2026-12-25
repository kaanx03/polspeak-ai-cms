package com.polspeak.ai.module.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/** A text with gaps to type the answers into. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FillInBlankModule(String id, @Nullable String text, List<Blank> blanks)
    implements LessonModule {

  /** One gap and the answers that count as correct. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Blank(String id, @Nullable String answer, List<String> alternatives) {

    public Blank {
      alternatives = Texts.items(alternatives);
    }
  }

  public FillInBlankModule {
    blanks = Texts.items(blanks);
  }

  @Override
  public ModuleType moduleType() {
    return ModuleType.FILL_IN_BLANK;
  }

  @Override
  public Optional<String> structureProblem() {
    if (blanks.isEmpty() || !Texts.hasPlaceholders(text, blanks.size())) {
      return Optional.of("The gaps of a fill-in-the-blank text do not match its answers.");
    }
    return blanks.stream().anyMatch(b -> Texts.blank(b.answer()))
        ? Optional.of("A gap of a fill-in-the-blank text has no answer.")
        : Optional.empty();
  }

  @Override
  public LessonModule repaired() {
    return new FillInBlankModule(
        id,
        Texts.tidy(text),
        blanks.stream()
            .map(b ->
                new Blank(
                    b.id(),
                    Texts.tidy(b.answer()),
                    Texts.distinct(
                        b.alternatives().stream().map(a -> String.valueOf(Texts.tidy(a))).toList(),
                        a -> a,
                        (first, _) -> first)))
            .toList());
  }

  @Override
  public List<String> visibleText() {
    var all = new ArrayList<>(Texts.present(text));
    blanks.forEach(b ->
        Stream.concat(Stream.ofNullable(b.answer()), b.alternatives().stream()).forEach(all::add));
    return all;
  }

  @Override
  public List<String> filledText() {
    return Texts.present(Texts.fill(text, blanks.stream().map(Blank::answer).toList()));
  }

  @Override
  public LessonModule withId(String newId) {
    return new FillInBlankModule(
        newId,
        text,
        IntStream.range(0, blanks.size())
            .mapToObj(i ->
                new Blank(
                    String.valueOf(i + 1), blanks.get(i).answer(), blanks.get(i).alternatives()))
            .toList());
  }
}
