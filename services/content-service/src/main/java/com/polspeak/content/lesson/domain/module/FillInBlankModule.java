package com.polspeak.content.lesson.domain.module;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** A text with gaps that the student fills in. */
public record FillInBlankModule(String id, @Nullable String text, List<Blank> blanks)
    implements LessonModule {

  /** One gap, with the answer and other spellings that also count. */
  public record Blank(String id, @Nullable String answer, List<String> alternatives) {
    public Blank {
      alternatives = Lists.copy(alternatives);
    }
  }

  public FillInBlankModule {
    blanks = Lists.copy(blanks);
  }

  @Override
  public String type() {
    return "fill_in_blank";
  }

  /** A gap without an answer can never be solved, so it is refused already in a draft. */
  @Override
  public void checkDraft(Findings findings) {
    findings.text("text", text);
    findings.uniqueIds("blanks", blanks.stream().map(Blank::id).toList());
    findings.placeholders("text", text, blanks.size());
    for (int i = 0; i < blanks.size(); i++) {
      Blank blank = blanks.get(i);
      String field = "blanks[" + i + "].";
      findings.required(field + "answer", blank.answer());
      findings.text(field + "answer", blank.answer());
      blank.alternatives().forEach(a -> findings.text(field + "alternatives", a));
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("text", text);
    findings.atLeast("blanks", blanks, 1);
  }
}
