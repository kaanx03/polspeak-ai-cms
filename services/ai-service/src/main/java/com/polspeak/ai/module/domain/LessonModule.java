package com.polspeak.ai.module.domain;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.List;
import java.util.Optional;

/** One block of a lesson. Written as JSON it has the shape of the API. */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
  @JsonSubTypes.Type(value = SectionModule.class, name = "section"),
  @JsonSubTypes.Type(value = TextModule.class, name = "text"),
  @JsonSubTypes.Type(value = FillInBlankModule.class, name = "fill_in_blank"),
  @JsonSubTypes.Type(value = InlineChoiceModule.class, name = "inline_choice"),
  @JsonSubTypes.Type(value = QuizModule.class, name = "quiz"),
  @JsonSubTypes.Type(value = TrueFalseModule.class, name = "true_false"),
  @JsonSubTypes.Type(value = MatchingModule.class, name = "matching"),
  @JsonSubTypes.Type(value = VocabularyModule.class, name = "vocabulary")
})
public sealed interface LessonModule
    permits SectionModule,
        TextModule,
        FillInBlankModule,
        InlineChoiceModule,
        QuizModule,
        TrueFalseModule,
        MatchingModule,
        VocabularyModule {

  String id();

  /** Which kind of module this is. */
  ModuleType moduleType();

  /** What is wrong with the shape of the module, if anything. */
  Optional<String> structureProblem();

  /** Without extra whitespace and repeated options. */
  LessonModule repaired();

  /** Everything a reader can see, including wrong options and addresses of files. */
  List<String> visibleText();

  /** The sentences of the module with the right answers filled in. */
  List<String> filledText();

  /** A copy with this id; the ids inside are numbered from 1. */
  LessonModule withId(String newId);

  /** A copy without the addresses of files. */
  default LessonModule withoutFiles() {
    return this;
  }

  /** A copy that keeps the files of an earlier version of the same module. */
  default LessonModule keepingFilesOf(LessonModule earlier) {
    return this;
  }
}
