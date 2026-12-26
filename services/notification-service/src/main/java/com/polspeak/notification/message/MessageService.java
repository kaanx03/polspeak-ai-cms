package com.polspeak.notification.message;

import com.polspeak.common.events.EventPublisher;
import com.polspeak.common.web.CurrentUser;
import com.polspeak.common.web.ProblemException;
import com.polspeak.notification.directory.Person;
import com.polspeak.notification.directory.PersonRepository;
import com.polspeak.notification.live.LiveDelivery;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A conversation is open to the student and to their teacher; for everyone else it is missing. */
@Service
@Transactional
public class MessageService {

  private final MessageRepository messages;
  private final PersonRepository people;
  private final LiveDelivery live;
  private final EventPublisher events;
  private final Clock clock;

  MessageService(
      MessageRepository messages,
      PersonRepository people,
      LiveDelivery live,
      EventPublisher events,
      Clock clock) {
    this.messages = messages;
    this.people = people;
    this.live = live;
    this.events = events;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  Page<Message> list(CurrentUser user, UUID learnerId, int page, int size) {
    conversation(user, learnerId);
    var newestFirst = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));
    return messages.findByLearnerId(learnerId, PageRequest.of(page, size, newestFirst));
  }

  Message send(CurrentUser user, UUID learnerId, String text, List<MessageFile> files) {
    Person person = conversation(user, learnerId);
    if (text.isBlank() && files.isEmpty()) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, "Write a message or add a file.");
    }
    if (text.indexOf('\0') >= 0 || files.stream().anyMatch(f -> f.name().indexOf('\0') >= 0)) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, "The message contains a character that cannot be stored.");
    }
    Sender sender = senderOf(user);
    Message saved = messages.save(new Message(learnerId, sender, text, files, now()));
    UUID recipient = sender == Sender.TEACHER ? person.getUserId() : person.getOwnerId();
    if (recipient != null) {
      live.push(recipient, learnerId, person.getOwnerId(), "message", MessageMapper.toDto(saved));
    }
    return saved;
  }

  void markRead(CurrentUser user, UUID learnerId) {
    conversation(user, learnerId);
    messages.markRead(learnerId, senderOf(user).other(), now());
  }

  @Transactional(readOnly = true)
  long unread(CurrentUser user, UUID learnerId) {
    conversation(user, learnerId);
    return messages.countByLearnerIdAndSenderAndReadAtIsNull(learnerId, senderOf(user).other());
  }

  @Transactional(readOnly = true)
  Map<String, Long> unreadOfTeacher(UUID teacherId) {
    return messages.unreadOfTeacher(teacherId, Sender.STUDENT).stream()
        .collect(Collectors.toMap(u -> u.learnerId().toString(), UnreadOfStudent::count));
  }

  @Transactional(readOnly = true)
  List<Message> latestOfTeacher(UUID teacherId) {
    // Two messages of one conversation can carry the same time; one of them is enough.
    return List.copyOf(
        messages.latestOfTeacher(teacherId).stream()
            .collect(
                Collectors.toMap(
                    Message::getLearnerId,
                    Function.identity(),
                    (first, _) -> first,
                    LinkedHashMap::new))
            .values());
  }

  /** Removes all messages with a student, and tells content-service which files can go. */
  void clear(CurrentUser teacher, UUID learnerId) {
    Person person = conversation(teacher, learnerId);
    List<UUID> files =
        messages.findByLearnerIdAndFilesIsNotNull(learnerId).stream()
            .flatMap(m -> m.getFiles().stream())
            .map(MessageFile::id)
            .toList();
    messages.deleteConversation(learnerId);
    events.publish(
        "conversation.cleared",
        learnerId,
        person.getOwnerId(),
        new ConversationCleared(learnerId, person.getOwnerId(), files));
  }

  /** Removes all messages with a deleted student. */
  public void deleteConversation(UUID learnerId) {
    messages.deleteConversation(learnerId);
  }

  private Person conversation(CurrentUser user, UUID learnerId) {
    var person =
        senderOf(user) == Sender.TEACHER
            ? people.findByLearnerIdAndOwnerId(learnerId, user.id())
            : people.findByLearnerIdAndUserId(learnerId, user.id());
    return person.orElseThrow(
        () -> new ProblemException(HttpStatus.NOT_FOUND, "This conversation does not exist."));
  }

  private static Sender senderOf(CurrentUser user) {
    return user.role().equals("TEACHER") ? Sender.TEACHER : Sender.STUDENT;
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }
}
