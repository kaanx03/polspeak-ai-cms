package com.polspeak.ai.module.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/** Statements to judge. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TrueFalseModule(String id, @Nullable String title, List<Statement> statements)
    implements LessonModule {

  /** One statement and whether it is true. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Statement(
      String id, @Nullable String statement, @JsonProperty("is_true") @Nullable Boolean isTrue) {}

  public TrueFalseModule {
    statements = Texts.items(statements);
  }

  @Override
  public ModuleType moduleType() {
    return ModuleType.TRUE_FALSE;
  }

  @Override
  public Optional<String> structureProblem() {
    boolean complete =
        !statements.isEmpty()
            && statements.stream().allMatch(s -> !Texts.blank(s.statement()) && s.isTrue() != null);
    return complete
        ? Optional.empty()
        : Optional.of("A true-or-false exercise has an incomplete statement.");
  }

  @Override
  public LessonModule repaired() {
    return new TrueFalseModule(
        id,
        Texts.tidy(title),
        statements.stream()
            .map(s -> new Statement(s.id(), Texts.tidy(s.statement()), s.isTrue()))
            .toList());
  }

  @Override
  public List<String> visibleText() {
    return Stream.concat(Texts.present(title).stream(), filledText().stream()).toList();
  }

  @Override
  public List<String> filledText() {
    return statements.stream().flatMap(s -> Texts.present(s.statement()).stream()).toList();
  }

  @Override
  public LessonModule withId(String newId) {
    return new TrueFalseModule(
        newId,
        title,
        IntStream.range(0, statements.size())
            .mapToObj(i ->
                new Statement(
                    String.valueOf(i + 1),
                    statements.get(i).statement(),
                    statements.get(i).isTrue()))
            .toList());
  }
}
