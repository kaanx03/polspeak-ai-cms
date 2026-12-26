package com.polspeak.content.demo;

import com.polspeak.content.lesson.domain.module.FillInBlankModule;
import com.polspeak.content.lesson.domain.module.InlineChoiceModule;
import com.polspeak.content.lesson.domain.module.LessonModule;
import com.polspeak.content.lesson.domain.module.MatchingModule;
import com.polspeak.content.lesson.domain.module.MatchingType;
import com.polspeak.content.lesson.domain.module.QuizModule;
import com.polspeak.content.lesson.domain.module.SectionModule;
import com.polspeak.content.lesson.domain.module.TextModule;
import com.polspeak.content.lesson.domain.module.TrueFalseModule;
import com.polspeak.content.lesson.domain.module.VocabularyModule;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** One sample lesson for each level. */
final class DemoLessons {

  record Sample(
      String topicTitle,
      String title,
      String description,
      boolean published,
      List<LessonModule> modules) {}

  private DemoLessons() {}

  static List<Sample> all() {
    return List.of(beginner(), elementary(), intermediate(), upper(), advanced(), proficient());
  }

  private static Sample beginner() {
    return new Sample(
        "The verb to be",
        "Hello, I am new here",
        "Introduce yourself and others with am, is and are.",
        true,
        List.of(
            new SectionModule("intro", "Meeting people"),
            text(
                "story",
                "Hi! I am Nina. I am a nurse. This is my friend Omar. He is a cook. We are"
                    + " neighbours, and our street is very quiet."),
            blanks(
                "gaps",
                "I {{1}} a student. She {{2}} my sister. They {{3}} at home.",
                "am",
                "is",
                "are"),
            quiz(
                "quiz",
                "Which sentence is correct?",
                "He is a driver.",
                "He are a driver.",
                "He am a driver."),
            vocabulary(
                "words",
                "New words",
                "neighbour",
                "a person who lives near you",
                "quiet",
                "with very little noise",
                "nurse",
                "a person who looks after sick people")));
  }

  private static Sample elementary() {
    return new Sample(
        "Past simple",
        "A day at the market",
        "Tell what happened yesterday with regular and irregular verbs.",
        true,
        List.of(
            text(
                "story",
                "Last Saturday Leo went to the market early. He bought apples, cheese and fresh"
                    + " bread. It started to rain, so he waited in a small cafe and drank tea."),
            truths(
                "check",
                "True or false?",
                new TrueFalseModule.Statement("1", "Leo went to the market on Saturday.", true),
                new TrueFalseModule.Statement("2", "He bought fish.", false),
                new TrueFalseModule.Statement("3", "He waited because of the rain.", true)),
            blanks(
                "gaps",
                "Yesterday I {{1}} (go) to the shop and {{2}} (buy) some milk. Then I {{3}}"
                    + " (walk) home.",
                "went",
                "bought",
                "walked"),
            pairs("match", "buy", "bought", "drink", "drank", "eat", "ate", "take", "took")));
  }

  private static Sample intermediate() {
    return new Sample(
        "Present perfect",
        "Have you ever tried it?",
        "Talk about experiences and choose between the present perfect and the past simple.",
        true,
        List.of(
            text(
                "rule",
                "Use the present perfect for experiences when the time does not matter: I have"
                    + " visited Lisbon. Use the past simple when you say when: I visited Lisbon"
                    + " in May."),
            choices(
                "choose",
                "Choose the right form",
                choice("1", "I {{1}} sushi before.", "have eaten", "ate", "have eaten"),
                choice("2", "We {{1}} that film last week.", "saw", "saw", "have seen"),
                choice("3", "She {{1}} to Peru twice.", "has been", "has been", "was being")),
            quiz(
                "quiz",
                "Which question asks about experience?",
                "Have you ever slept in a tent?",
                "Did you sleep well last night?",
                "Are you sleeping now?"),
            blanks(
                "gaps",
                "I have never {{1}} (ride) a horse, but my brother has {{2}} (ride) one many"
                    + " times.",
                "ridden",
                "ridden")));
  }

  private static Sample upper() {
    return new Sample(
        "Conditionals",
        "What would you do with a free year?",
        "Imagine unreal situations with the second and third conditional.",
        true,
        List.of(
            text(
                "scene",
                "Imagine that your employer offered you a paid year off. Would you travel, study"
                    + " or build something? If you had started planning last year, how would"
                    + " things be different now?"),
            choices(
                "choose",
                "Second or third conditional?",
                choice(
                    "1",
                    "If I had more time, I {{1}} an instrument.",
                    "would learn",
                    "would learn",
                    "will learn",
                    "had learned"),
                choice(
                    "2",
                    "If she had left earlier, she {{1}} the train.",
                    "would have caught",
                    "would catch",
                    "would have caught",
                    "caught")),
            quiz(
                "quiz",
                "Which sentence describes a past that did not happen?",
                "If we had booked, we would have had a table.",
                "If we book, we will get a table.",
                "If we booked, we would get a table."),
            pairs(
                "match",
                "take a gap year",
                "spend a year away from study or work",
                "make ends meet",
                "have just enough money to live",
                "broaden your horizons",
                "gain new knowledge and experience")));
  }

  private static Sample advanced() {
    return new Sample(
        "Inversion for emphasis",
        "Rarely have we seen such change",
        "Add weight to formal writing by putting negative adverbials first.",
        true,
        List.of(
            text(
                "model",
                "Not only did the library extend its opening hours, but it also opened a quiet"
                    + " study floor. Rarely has a small change been received so warmly. Only"
                    + " after a month did the staff realise how many people had been waiting for"
                    + " it."),
            blanks(
                "gaps",
                "Never {{1}} I read such a clear report. Not until the meeting ended {{2}} we"
                    + " understand the risk.",
                "have",
                "did"),
            quiz(
                "quiz",
                "Which sentence uses inversion correctly?",
                "No sooner had we arrived than the talk began.",
                "No sooner we had arrived than the talk began.",
                "No sooner did we arrived than the talk began."),
            truths(
                "check",
                "About the style",
                new TrueFalseModule.Statement(
                    "1", "Inversion is typical of formal or emphatic English.", true),
                new TrueFalseModule.Statement(
                    "2",
                    "Seldom at the start of a sentence keeps the normal word order.",
                    false))));
  }

  /** Left as a draft, to show how an unfinished lesson looks. */
  private static Sample proficient() {
    return new Sample(
        "Idiom and connotation",
        "Thrifty or stingy?",
        "Compare words that share a meaning but not an attitude.",
        false,
        List.of(
            new SectionModule("intro", "Same facts, different judgement"),
            text(
                "task",
                "A colleague keeps receipts and rarely orders dessert. Describe this person once"
                    + " as a friend would and once as a critic would."),
            vocabulary(
                "words",
                "Pairs to compare",
                "thrifty",
                "careful with money, said with approval",
                "stingy",
                "unwilling to spend or share, said with disapproval",
                "tenacious",
                "not giving up, usually admired",
                "obstinate",
                "refusing to change, usually criticised")));
  }

  private static TextModule text(String id, String text) {
    return new TextModule(id, text, null);
  }

  private static FillInBlankModule blanks(String id, String text, String... answers) {
    var blanks =
        IntStream.range(0, answers.length)
            .mapToObj(
                i -> new FillInBlankModule.Blank(Integer.toString(i + 1), answers[i], List.of()))
            .toList();
    return new FillInBlankModule(id, text, blanks);
  }

  private static QuizModule quiz(String id, String question, String correct, String... wrong) {
    var options = new ArrayList<QuizModule.Option>();
    options.add(new QuizModule.Option("a", correct, true));
    for (String text : wrong) {
      options.add(
          new QuizModule.Option(String.valueOf((char) ('a' + options.size())), text, false));
    }
    return new QuizModule(id, question, options, null, null, null, null);
  }

  private static TrueFalseModule truths(
      String id, String title, TrueFalseModule.Statement... statements) {
    return new TrueFalseModule(id, title, List.of(statements));
  }

  private static InlineChoiceModule choices(
      String id, String title, InlineChoiceModule.Sentence... sentences) {
    return new InlineChoiceModule(id, title, List.of(sentences));
  }

  private static InlineChoiceModule.Sentence choice(
      String id, String text, String correct, String... options) {
    return new InlineChoiceModule.Sentence(
        id, text, List.of(new InlineChoiceModule.Blank("1", List.of(options), correct)));
  }

  /** Takes words and their partners in turn. */
  private static MatchingModule pairs(String id, String... entries) {
    var pairs =
        IntStream.range(0, entries.length / 2)
            .mapToObj(i ->
                new MatchingModule.Pair(
                    Integer.toString(i + 1), entries[2 * i], entries[2 * i + 1], null))
            .toList();
    return new MatchingModule(id, MatchingType.WORD_DEFINITION, pairs);
  }

  /** Takes words and their definitions in turn. */
  private static VocabularyModule vocabulary(String id, String title, String... entries) {
    var items =
        IntStream.range(0, entries.length / 2)
            .mapToObj(i ->
                new VocabularyModule.Item(
                    Integer.toString(i + 1),
                    entries[2 * i],
                    entries[2 * i + 1],
                    null,
                    null,
                    null,
                    null))
            .toList();
    return new VocabularyModule(id, title, items);
  }
}
