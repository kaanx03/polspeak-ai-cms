package com.polspeak.content.demo;

import com.polspeak.content.curriculum.application.CreateTopicUseCase;
import com.polspeak.content.curriculum.application.TopicDraft;
import com.polspeak.content.curriculum.application.TopicSnapshot;
import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import com.polspeak.content.lesson.application.CreateLessonUseCase;
import com.polspeak.content.lesson.application.PublishLessonUseCase;
import com.polspeak.content.lesson.domain.LessonContent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * A curriculum and sample lessons for demonstrations, created once through the same use cases as
 * any other, so that every rule applies to them.
 */
@Component
@ConditionalOnBooleanProperty("polspeak.demo-data")
class DemoData implements ApplicationRunner {

  /** The account of the demonstration teacher in user-service. */
  static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000001");

  private static final Logger LOG = LoggerFactory.getLogger(DemoData.class);

  private final CurriculumTopicRepository topics;
  private final CreateTopicUseCase createTopic;
  private final CreateLessonUseCase createLesson;
  private final PublishLessonUseCase publishLesson;
  private final TransactionTemplate transaction;

  DemoData(
      CurriculumTopicRepository topics,
      CreateTopicUseCase createTopic,
      CreateLessonUseCase createLesson,
      PublishLessonUseCase publishLesson,
      TransactionTemplate transaction) {
    this.topics = topics;
    this.createTopic = createTopic;
    this.createLesson = createLesson;
    this.publishLesson = publishLesson;
    this.transaction = transaction;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (topics.existsByOwnerId(OWNER)) {
      return;
    }
    transaction.executeWithoutResult(_ -> create());
    LOG.info("Demonstration curriculum and lessons are created");
  }

  private void create() {
    Map<String, TopicSnapshot> created = new HashMap<>();
    for (DemoCurriculum.Topic topic : DemoCurriculum.TOPICS) {
      var draft =
          new TopicDraft(
              topic.level(),
              topic.category(),
              topic.title(),
              topic.description(),
              null,
              DemoCurriculum.PREREQUISITES.getOrDefault(topic.title(), List.of()).stream()
                  .map(title -> created.get(title).id())
                  .collect(Collectors.toSet()));
      created.put(topic.title(), createTopic.create(OWNER, draft));
    }
    for (DemoLessons.Sample sample : DemoLessons.all()) {
      TopicSnapshot topic = created.get(sample.topicTitle());
      var content =
          new LessonContent(
              topic.level(), sample.title(), sample.description(), topic.id(), sample.modules());
      var lesson = createLesson.create(OWNER, content).lesson();
      if (sample.published()) {
        publishLesson.publish(OWNER, lesson.id(), lesson.version());
      }
    }
  }
}
