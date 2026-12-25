package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Statements that the student marks as true or false. */
public record TrueFalseModule(String id, @Nullable String title, List<Statement> statements)
    implements LessonModule {

  /** One statement and whether it is true. */
  public record Statement(
      String id, @Nullable String statement, @JsonProperty("is_true") @Nullable Boolean isTrue) {}

  public TrueFalseModule {
    statements = Lists.copy(statements);
  }

  @Override
  public String type() {
    return "true_false";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.text("title", title);
    findings.uniqueIds("statements", statements.stream().map(Statement::id).toList());
    for (int i = 0; i < statements.size(); i++) {
      findings.text("statements[" + i + "].statement", statements.get(i).statement());
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.atLeast("statements", statements, 1);
    for (int i = 0; i < statements.size(); i++) {
      String field = "statements[" + i + "].";
      findings.required(field + "statement", statements.get(i).statement());
      if (statements.get(i).isTrue() == null) {
        findings.add(field + "is_true", "say whether the statement is true");
      }
    }
  }
}
