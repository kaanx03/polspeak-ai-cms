package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Sentences in which the student picks the right word for each gap. */
public record InlineChoiceModule(String id, @Nullable String title, List<Sentence> sentences)
    implements LessonModule {

  /** One sentence with its gaps. */
  public record Sentence(String id, @Nullable String text, List<Blank> blanks) {
    public Sentence {
      blanks = Lists.copy(blanks);
    }
  }

  /** The choices for one gap. */
  public record Blank(
      String id,
      List<String> options,
      @JsonProperty("correct_option") @Nullable String correctOption) {
    public Blank {
      options = Lists.copy(options);
    }
  }

  public InlineChoiceModule {
    sentences = Lists.copy(sentences);
  }

  @Override
  public String type() {
    return "inline_choice";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.text("title", title);
    findings.uniqueIds("sentences", sentences.stream().map(Sentence::id).toList());
    for (int i = 0; i < sentences.size(); i++) {
      Sentence sentence = sentences.get(i);
      String field = "sentences[" + i + "].";
      findings.text(field + "text", sentence.text());
      findings.uniqueIds(field + "blanks", sentence.blanks().stream().map(Blank::id).toList());
      findings.placeholders(field + "text", sentence.text(), sentence.blanks().size());
      for (int j = 0; j < sentence.blanks().size(); j++) {
        Blank blank = sentence.blanks().get(j);
        findings.choices(
            field + "blanks[" + j + "].options", blank.options(), blank.correctOption());
      }
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.atLeast("sentences", sentences, 1);
    for (int i = 0; i < sentences.size(); i++) {
      Sentence sentence = sentences.get(i);
      String field = "sentences[" + i + "].";
      findings.required(field + "text", sentence.text());
      findings.atLeast(field + "blanks", sentence.blanks(), 1);
      for (int j = 0; j < sentence.blanks().size(); j++) {
        Blank blank = sentence.blanks().get(j);
        findings.completeChoices(
            field + "blanks[" + j + "].options", blank.options(), blank.correctOption());
      }
    }
  }
}
