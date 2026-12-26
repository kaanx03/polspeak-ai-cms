package com.polspeak.ai.module.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/** Words with their meanings. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record VocabularyModule(String id, @Nullable String title, List<Item> items)
    implements LessonModule {

  /** One word. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Item(
      String id,
      @Nullable String word,
      @Nullable String definition,
      @JsonProperty("image_url") @Nullable String imageUrl,
      @JsonProperty("image_name") @Nullable String imageName,
      @JsonProperty("audio_url") @Nullable String audioUrl,
      @JsonProperty("audio_name") @Nullable String audioName) {

    /** A word without files. */
    public Item(String id, @Nullable String word, @Nullable String definition) {
      this(id, word, definition, null, null, null, null);
    }

    private Item with(String newId, @Nullable String newWord, @Nullable String newDefinition) {
      return new Item(newId, newWord, newDefinition, imageUrl, imageName, audioUrl, audioName);
    }
  }

  public VocabularyModule {
    items = Texts.items(items);
  }

  @Override
  public ModuleType moduleType() {
    return ModuleType.VOCABULARY;
  }

  @Override
  public Optional<String> structureProblem() {
    if (items.isEmpty()
        || items.stream().anyMatch(i -> Texts.blank(i.word()) || Texts.blank(i.definition()))) {
      return Optional.of("A vocabulary list has an incomplete entry.");
    }
    return Texts.repeats(items, Item::word)
        ? Optional.of("A vocabulary list repeats a word.")
        : Optional.empty();
  }

  @Override
  public LessonModule repaired() {
    return new VocabularyModule(
        id,
        Texts.tidy(title),
        items.stream()
            .map(i -> i.with(i.id(), Texts.tidy(i.word()), Texts.tidy(i.definition())))
            .toList());
  }

  @Override
  public List<String> visibleText() {
    return Stream.concat(
            Texts.present(title).stream(),
            items.stream()
                .flatMap(i ->
                    Texts.present(
                        i.word(),
                        i.definition(),
                        i.imageUrl(),
                        i.imageName(),
                        i.audioUrl(),
                        i.audioName())
                        .stream()))
        .toList();
  }

  @Override
  public List<String> filledText() {
    return items.stream()
        .map(i -> String.join(": ", Texts.present(i.word(), i.definition())))
        .toList();
  }

  @Override
  public LessonModule withId(String newId) {
    return new VocabularyModule(
        newId,
        title,
        IntStream.range(0, items.size())
            .mapToObj(i ->
                items
                    .get(i)
                    .with(String.valueOf(i + 1), items.get(i).word(), items.get(i).definition()))
            .toList());
  }

  @Override
  public LessonModule withoutFiles() {
    return new VocabularyModule(
        id, title, items.stream().map(i -> new Item(i.id(), i.word(), i.definition())).toList());
  }

  @Override
  public LessonModule keepingFilesOf(LessonModule earlier) {
    if (!(earlier instanceof VocabularyModule old)) {
      return this;
    }
    return new VocabularyModule(
        id,
        title,
        items.stream()
            .map(i ->
                old.items.stream()
                    .filter(o -> Texts.key(o.word()).equals(Texts.key(i.word())))
                    .findFirst()
                    .map(o -> o.with(i.id(), i.word(), i.definition()))
                    .orElse(i))
            .toList());
  }
}
