package com.polspeak.content.demo;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.curriculum.domain.TopicCategory;
import java.util.List;
import java.util.Map;

/** Five topics for each level, in the order in which they can be taught. */
final class DemoCurriculum {

  record Topic(CefrLevel level, TopicCategory category, String title, String description) {}

  /** For a topic, the titles of earlier topics that it builds on. */
  static final Map<String, List<String>> PREREQUISITES =
      Map.of(
          "Past simple", List.of("The verb to be"),
          "Food and shopping", List.of("Numbers and prices"),
          "Present perfect", List.of("Past simple"),
          "Short news stories", List.of("Past simple"),
          "Conditionals", List.of("Present perfect"),
          "Debating an issue", List.of("Opinion essay"),
          "Inversion for emphasis", List.of("Conditionals"),
          "Formal proposals", List.of("Opinion essay", "Academic collocations"),
          "Cleft sentences and fronting", List.of("Inversion for emphasis"));

  static final List<Topic> TOPICS =
      List.of(
          topic(
              CefrLevel.A1,
              TopicCategory.GRAMMAR,
              "The verb to be",
              "Introducing yourself and describing people with am, is and are."),
          topic(
              CefrLevel.A1,
              TopicCategory.VOCABULARY,
              "Family members",
              "Names for relatives and how to talk about your own family."),
          topic(
              CefrLevel.A1,
              TopicCategory.SPEAKING,
              "Greetings and introductions",
              "Saying hello, giving your name and asking how someone is."),
          topic(
              CefrLevel.A1,
              TopicCategory.LISTENING,
              "Numbers and prices",
              "Catching numbers, times and prices in short exchanges."),
          topic(
              CefrLevel.A1,
              TopicCategory.READING,
              "Signs and notices",
              "Understanding short signs seen in shops, streets and stations."),
          topic(
              CefrLevel.A2,
              TopicCategory.GRAMMAR,
              "Past simple",
              "Regular and irregular verbs for finished events in the past."),
          topic(
              CefrLevel.A2,
              TopicCategory.VOCABULARY,
              "Food and shopping",
              "Food words, quantities and useful phrases in a shop."),
          topic(
              CefrLevel.A2,
              TopicCategory.SPEAKING,
              "Asking for directions",
              "Asking the way and giving simple directions in a town."),
          topic(
              CefrLevel.A2,
              TopicCategory.WRITING,
              "A postcard or short message",
              "Writing a few connected sentences about a trip or a plan."),
          topic(
              CefrLevel.A2,
              TopicCategory.CULTURE,
              "Mealtimes around the world",
              "Comparing eating habits with simple descriptions."),
          topic(
              CefrLevel.B1,
              TopicCategory.GRAMMAR,
              "Present perfect",
              "Experiences and recent events, and how they differ from the past simple."),
          topic(
              CefrLevel.B1,
              TopicCategory.VOCABULARY,
              "Work and jobs",
              "Talking about duties, workplaces and applying for a job."),
          topic(
              CefrLevel.B1,
              TopicCategory.LISTENING,
              "Announcements",
              "Picking out the important information in travel and public announcements."),
          topic(
              CefrLevel.B1,
              TopicCategory.SPEAKING,
              "Making plans together",
              "Suggesting, agreeing and politely disagreeing."),
          topic(
              CefrLevel.B1,
              TopicCategory.READING,
              "Short news stories",
              "Finding the main facts in an everyday news report."),
          topic(
              CefrLevel.B2,
              TopicCategory.GRAMMAR,
              "Conditionals",
              "Real and unreal conditions, including mixed conditionals."),
          topic(
              CefrLevel.B2,
              TopicCategory.VOCABULARY,
              "The environment",
              "Words and collocations for climate, energy and waste."),
          topic(
              CefrLevel.B2,
              TopicCategory.WRITING,
              "Opinion essay",
              "Building an argument with a clear structure and linking words."),
          topic(
              CefrLevel.B2,
              TopicCategory.SPEAKING,
              "Debating an issue",
              "Defending a position and responding to other views."),
          topic(
              CefrLevel.B2,
              TopicCategory.CULTURE,
              "Remote work and city life",
              "How ways of working change the places where people live."),
          topic(
              CefrLevel.C1,
              TopicCategory.GRAMMAR,
              "Inversion for emphasis",
              "Formal structures such as never have I and not only did they."),
          topic(
              CefrLevel.C1,
              TopicCategory.VOCABULARY,
              "Academic collocations",
              "Word partnerships common in research and reports."),
          topic(
              CefrLevel.C1,
              TopicCategory.READING,
              "Critical reading",
              "Recognising stance, assumptions and hedged claims."),
          topic(
              CefrLevel.C1,
              TopicCategory.LISTENING,
              "Lectures and talks",
              "Following the structure of an extended talk and taking notes."),
          topic(
              CefrLevel.C1,
              TopicCategory.WRITING,
              "Formal proposals",
              "Writing persuasive, well organised proposals."),
          topic(
              CefrLevel.C2,
              TopicCategory.VOCABULARY,
              "Idiom and connotation",
              "Choosing between near-synonyms by register and association."),
          topic(
              CefrLevel.C2,
              TopicCategory.GRAMMAR,
              "Cleft sentences and fronting",
              "Controlling focus and rhythm in complex sentences."),
          topic(
              CefrLevel.C2,
              TopicCategory.READING,
              "Literary prose",
              "Interpreting implication, irony and narrative voice."),
          topic(
              CefrLevel.C2,
              TopicCategory.SPEAKING,
              "Diplomatic negotiation",
              "Managing disagreement with precision and tact."),
          topic(
              CefrLevel.C2,
              TopicCategory.CULTURE,
              "Language change",
              "How and why English usage shifts over time."));

  private DemoCurriculum() {}

  private static Topic topic(
      CefrLevel level, TopicCategory category, String title, String description) {
    return new Topic(level, category, title, description);
  }
}
