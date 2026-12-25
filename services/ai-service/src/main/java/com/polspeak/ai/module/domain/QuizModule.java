package com.polspeak.ai.module.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/** A question with exactly one correct option. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record QuizModule(
    String id,
    @Nullable String question,
    List<Option> options,
    @JsonProperty("image_url") @Nullable String imageUrl,
    @JsonProperty("image_name") @Nullable String imageName,
    @JsonProperty("audio_url") @Nullable String audioUrl,
    @JsonProperty("audio_name") @Nullable String audioName)
    implements LessonModule {

  /** One possible answer. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Option(String id, @Nullable String text, @Nullable Boolean correct) {

    private boolean isCorrect() {
      return Boolean.TRUE.equals(correct);
    }
  }

  public QuizModule {
    options = Texts.items(options);
  }

  /** A question without files. */
  public QuizModule(String id, @Nullable String question, List<Option> options) {
    this(id, question, options, null, null, null, null);
  }

  @Override
  public ModuleType moduleType() {
    return ModuleType.QUIZ;
  }

  @Override
  public Optional<String> structureProblem() {
    if (Texts.blank(question)) {
      return Optional.of("A quiz has no question.");
    }
    if (options.size() < 2 || options.stream().anyMatch(o -> Texts.blank(o.text()))) {
      return Optional.of("A quiz needs at least two options with a text.");
    }
    if (Texts.repeats(options, Option::text)) {
      return Optional.of("A quiz repeats an option.");
    }
    long correct = options.stream().filter(Option::isCorrect).count();
    return correct == 1
        ? Optional.empty()
        : Optional.of("A quiz needs exactly one correct option, but has " + correct + ".");
  }

  @Override
  public LessonModule repaired() {
    List<Option> tidy =
        options.stream().map(o -> new Option(o.id(), Texts.tidy(o.text()), o.correct())).toList();
    return new QuizModule(
        id,
        Texts.tidy(question),
        Texts.distinct(
            tidy,
            Option::text,
            (first, next) ->
                new Option(first.id(), first.text(), first.isCorrect() || next.isCorrect())),
        imageUrl,
        imageName,
        audioUrl,
        audioName);
  }

  @Override
  public List<String> visibleText() {
    return Stream.concat(
            Texts.present(question, imageUrl, imageName, audioUrl, audioName).stream(),
            options.stream().flatMap(o -> Texts.present(o.text()).stream()))
        .toList();
  }

  @Override
  public List<String> filledText() {
    return Stream.concat(
            Texts.present(question).stream(),
            options.stream()
                .filter(Option::isCorrect)
                .flatMap(o -> Texts.present(o.text()).stream()))
        .toList();
  }

  @Override
  public LessonModule withId(String newId) {
    return new QuizModule(
        newId,
        question,
        IntStream.range(0, options.size())
            .mapToObj(i ->
                new Option(String.valueOf(i + 1), options.get(i).text(), options.get(i).correct()))
            .toList(),
        imageUrl,
        imageName,
        audioUrl,
        audioName);
  }

  @Override
  public LessonModule withoutFiles() {
    return new QuizModule(id, question, options);
  }

  @Override
  public LessonModule keepingFilesOf(LessonModule earlier) {
    return earlier instanceof QuizModule old
        ? new QuizModule(
            id, question, options, old.imageUrl, old.imageName, old.audioUrl, old.audioName)
        : this;
  }
}
