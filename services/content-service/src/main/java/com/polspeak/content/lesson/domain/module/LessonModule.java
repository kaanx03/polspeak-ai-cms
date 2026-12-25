package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * One block of a lesson. All blocks of a lesson are stored together as one JSON document, in which
 * the property {@code type} selects the record.
 *
 * <p>Each type is checked in two strengths: a draft only has to be well formed, and a published
 * lesson also has to be complete.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
  @JsonSubTypes.Type(value = SectionModule.class, name = "section"),
  @JsonSubTypes.Type(value = TextModule.class, name = "text"),
  @JsonSubTypes.Type(value = FillInBlankModule.class, name = "fill_in_blank"),
  @JsonSubTypes.Type(value = InlineChoiceModule.class, name = "inline_choice"),
  @JsonSubTypes.Type(value = QuizModule.class, name = "quiz"),
  @JsonSubTypes.Type(value = TrueFalseModule.class, name = "true_false"),
  @JsonSubTypes.Type(value = MatchingModule.class, name = "matching"),
  @JsonSubTypes.Type(value = VocabularyModule.class, name = "vocabulary"),
  @JsonSubTypes.Type(value = ImageChoiceModule.class, name = "image_choice"),
  @JsonSubTypes.Type(value = ImageModule.class, name = "image"),
  @JsonSubTypes.Type(value = AudioModule.class, name = "audio"),
  @JsonSubTypes.Type(value = PdfModule.class, name = "pdf"),
  @JsonSubTypes.Type(value = YoutubeModule.class, name = "youtube"),
  @JsonSubTypes.Type(value = LinkModule.class, name = "link"),
  @JsonSubTypes.Type(value = WordwallModule.class, name = "wordwall"),
  @JsonSubTypes.Type(value = MiroModule.class, name = "miro"),
  @JsonSubTypes.Type(value = QuizletModule.class, name = "quizlet"),
  @JsonSubTypes.Type(value = GeniallyModule.class, name = "genially"),
  @JsonSubTypes.Type(value = BaamboozleModule.class, name = "baamboozle")
})
public sealed interface LessonModule
    permits SectionModule,
        TextModule,
        FillInBlankModule,
        InlineChoiceModule,
        QuizModule,
        TrueFalseModule,
        MatchingModule,
        VocabularyModule,
        ImageChoiceModule,
        ImageModule,
        AudioModule,
        PdfModule,
        YoutubeModule,
        LinkModule,
        WordwallModule,
        MiroModule,
        QuizletModule,
        GeniallyModule,
        BaamboozleModule {

  String id();

  /** The value of the property {@code type}. */
  String type();

  /** Reports what is wrong with the structure. */
  void checkDraft(Findings findings);

  /** Reports what is still missing before students can see the block. */
  void checkComplete(Findings findings);
}
