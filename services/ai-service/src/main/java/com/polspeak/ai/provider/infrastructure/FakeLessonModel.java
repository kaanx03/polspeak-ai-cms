package com.polspeak.ai.provider.infrastructure;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.FillInBlankModule;
import com.polspeak.ai.module.domain.InlineChoiceModule;
import com.polspeak.ai.module.domain.LessonContent;
import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.module.domain.MatchingModule;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.module.domain.QuizModule;
import com.polspeak.ai.module.domain.SectionModule;
import com.polspeak.ai.module.domain.TextModule;
import com.polspeak.ai.module.domain.TrueFalseModule;
import com.polspeak.ai.module.domain.VocabularyModule;
import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelReply;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import tools.jackson.databind.json.JsonMapper;

/**
 * Returns fixed lessons without a network or a key. A marker in the note or the source text breaks
 * the output on purpose, for tests and demonstrations.
 */
public final class FakeLessonModel implements LessonModel {

  public static final String TWO_CORRECT = "[fake:two-correct]";
  public static final String ALWAYS_BROKEN = "[fake:always-broken]";
  public static final String TOO_HARD = "[fake:too-hard]";
  public static final String DOWN = "[fake:down]";

  private static final int CHARACTERS_PER_TOKEN = 4;
  private static final long SPREAD = 0x9E3779B97F4A7C15L;

  record Gap(String text, String answer, List<String> wrong) {}

  record Question(String question, String answer, List<String> wrong) {}

  record Fact(String statement, @JsonProperty("is_true") boolean isTrue) {}

  record Word(String word, String definition) {}

  /** One story with its exercises. Those of each level are stored in {@code fake-lessons}. */
  record Material(
      String title,
      List<String> passage,
      List<Gap> gaps,
      List<Question> questions,
      List<Fact> facts,
      List<Word> words) {}

  private final Map<CefrLevel, List<Material>> materials = new EnumMap<>(CefrLevel.class);

  public FakeLessonModel(JsonMapper json) {
    for (CefrLevel level : CefrLevel.values()) {
      materials.put(level, load(json, level));
    }
  }

  @Override
  public String provider() {
    return "fake";
  }

  @Override
  public String model() {
    return "fixed-lessons";
  }

  @Override
  public ModelReply generate(LessonPrompt prompt) {
    if (marked(prompt, DOWN)) {
      throw new ProviderUnavailableException("The fake provider was told to be down.");
    }
    CefrLevel level =
        switch (prompt.task()) {
          case EASIER -> CefrLevel.ofRank(prompt.level().rank() - 1);
          case HARDER -> CefrLevel.ofRank(prompt.level().rank() + 1);
          case LESSON, FROM_TEXT, REGENERATE, SIMPLIFY -> prompt.level();
        };
    // The same request gives the same lesson; another topic or try gives another selection.
    int seed = Math.floorMod(prompt.topic().hashCode(), 1000) + prompt.attempt();
    if (prompt.task() == LessonPrompt.Task.REGENERATE) {
      seed++;
    }
    List<Material> stories = materials.get(marked(prompt, TOO_HARD) ? CefrLevel.C2 : level);
    Material material = stories.get(seed % stories.size());
    String topic = prompt.topic().isBlank() ? material.title() : prompt.topic();
    List<LessonModule> modules = new ArrayList<>();
    for (ModuleType type : prompt.moduleTypes()) {
      modules.add(module(type, material, topic, seed));
    }
    if (marked(prompt, ALWAYS_BROKEN) || (marked(prompt, TWO_CORRECT) && prompt.attempt() == 1)) {
      breakQuiz(modules, material);
    }
    var content =
        new LessonContent(
            shorten(topic + ": " + material.title()),
            shorten("A " + level + " lesson about " + topic + "."),
            modules);
    int characters =
        modules.stream().flatMap(m -> m.visibleText().stream()).mapToInt(String::length).sum();
    return new ModelReply(
        model(),
        content,
        prompt.estimatedInputTokens(),
        Math.min(prompt.maxOutputTokens(), characters / CHARACTERS_PER_TOKEN));
  }

  private static boolean marked(LessonPrompt prompt, String marker) {
    return (prompt.note() != null && prompt.note().contains(marker))
        || (prompt.sourceText() != null && prompt.sourceText().contains(marker));
  }

  private static void breakQuiz(List<LessonModule> modules, Material material) {
    Question question = material.questions().getFirst();
    var broken =
        new QuizModule(
            "quiz-1",
            question.question(),
            List.of(
                new QuizModule.Option("1", question.answer(), true),
                new QuizModule.Option("2", question.wrong().getFirst(), true)));
    int quiz =
        IntStream.range(0, modules.size())
            .filter(i -> modules.get(i) instanceof QuizModule)
            .findFirst()
            .orElse(-1);
    if (quiz < 0) {
      modules.add(broken);
    } else {
      modules.set(quiz, broken);
    }
  }

  private static LessonModule module(ModuleType type, Material material, String topic, int seed) {
    String id = type.key() + "-1";
    return switch (type) {
      case SECTION -> new SectionModule(id, shorten(topic));
      case TEXT -> new TextModule(id, passage(material, seed), null);
      case FILL_IN_BLANK -> fillInBlank(id, pick(material.gaps(), seed, 0, 3));
      case INLINE_CHOICE -> inlineChoice(id, pick(material.gaps(), seed, 3, 2), seed);
      case QUIZ -> quiz(id, pick(material.questions(), seed, 0, 1).getFirst(), seed);
      case TRUE_FALSE ->
          new TrueFalseModule(
              id,
              "True or false?",
              numbered(
                  pick(material.facts(), seed, 0, 3),
                  (number, f) -> new TrueFalseModule.Statement(number, f.statement(), f.isTrue())));
      case MATCHING ->
          new MatchingModule(
              id,
              "WORD_DEFINITION",
              numbered(
                  pick(material.words(), seed, 0, 4),
                  (number, w) -> new MatchingModule.Pair(number, w.word(), w.definition(), null)));
      case VOCABULARY ->
          new VocabularyModule(
              id,
              "Words",
              numbered(
                  pick(material.words(), seed, 3, 3),
                  (number, w) -> new VocabularyModule.Item(number, w.word(), w.definition())));
    };
  }

  private static LessonModule fillInBlank(String id, List<Gap> gaps) {
    String text =
        IntStream.range(0, gaps.size())
            .mapToObj(i -> gaps.get(i).text().replace("{}", "{{" + (i + 1) + "}}"))
            .collect(Collectors.joining(" "));
    return new FillInBlankModule(
        id,
        text,
        numbered(gaps, (number, g) -> new FillInBlankModule.Blank(number, g.answer(), List.of())));
  }

  private static LessonModule inlineChoice(String id, List<Gap> gaps, int seed) {
    return new InlineChoiceModule(
        id,
        "Choose the right word",
        numbered(
            gaps,
            (number, g) ->
                new InlineChoiceModule.Sentence(
                    number,
                    g.text().replace("{}", "{{1}}"),
                    List.of(
                        new InlineChoiceModule.Choice(
                            number, mixed(g.answer(), g.wrong(), seed), g.answer())))));
  }

  private static LessonModule quiz(String id, Question question, int seed) {
    return new QuizModule(
        id,
        question.question(),
        numbered(
            mixed(question.answer(), question.wrong(), seed),
            (number, text) -> new QuizModule.Option(number, text, text.equals(question.answer()))));
  }

  private static List<String> mixed(String answer, List<String> wrong, int seed) {
    List<String> options = new ArrayList<>(wrong);
    options.add(Math.floorMod(seed, wrong.size() + 1), answer);
    return options;
  }

  /** Half of the sentences in their order, so that lessons of one level are not all the same. */
  private static String passage(Material material, int seed) {
    List<String> sentences = material.passage();
    List<String> kept = pick(sentences, seed, 0, Math.ceilDiv(sentences.size(), 2));
    return sentences.stream().filter(kept::contains).collect(Collectors.joining(" "));
  }

  /** Some of the items, in an order that depends on the seed. */
  private static <T> List<T> pick(List<T> items, int seed, int skip, int count) {
    List<T> mixed = new ArrayList<>(items);
    // Close seeds would give nearly the same order, so they are spread first.
    Collections.shuffle(mixed, new Random(seed * SPREAD));
    return mixed.stream().skip(skip).limit(count).toList();
  }

  private interface Numbering<T, R> {
    R apply(String number, T item);
  }

  private static <T, R> List<R> numbered(List<T> items, Numbering<T, R> create) {
    return IntStream.range(0, items.size())
        .mapToObj(i -> create.apply(String.valueOf(i + 1), items.get(i)))
        .toList();
  }

  private static String shorten(String text) {
    return text.length() <= 200 ? text : text.substring(0, 200);
  }

  private static List<Material> load(JsonMapper json, CefrLevel level) {
    String resource = "/fake-lessons/" + level + ".json";
    try (InputStream in = FakeLessonModel.class.getResourceAsStream(resource)) {
      if (in == null) {
        throw new IllegalStateException("The fake lesson " + resource + " is missing");
      }
      return List.of(json.readValue(in, Material[].class));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
