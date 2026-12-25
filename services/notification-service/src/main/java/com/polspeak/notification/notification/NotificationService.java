package com.polspeak.notification.notification;

import com.polspeak.common.web.ProblemException;
import com.polspeak.notification.live.LiveDelivery;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A user reaches only their own notifications. */
@Service
@Transactional
public class NotificationService {

  private final NotificationRepository notifications;
  private final LiveDelivery live;
  private final Clock clock;

  NotificationService(NotificationRepository notifications, LiveDelivery live, Clock clock) {
    this.notifications = notifications;
    this.live = live;
    this.clock = clock;
  }

  /**
   * Stores a notification and announces it to the open browsers of the user.
   *
   * @param learnerId the student it is about, or {@code null}
   */
  void tell(
      UUID userId,
      @Nullable UUID learnerId,
      @Nullable UUID ownerId,
      NotificationContent content) {
    Notification saved =
        notifications.save(new Notification(userId, learnerId, content, now()));
    live.push(userId, userId, ownerId, "notification", NotificationMapper.toDto(saved));
  }

  @Transactional(readOnly = true)
  Page<Notification> list(UUID userId, int page, int size) {
    var newestFirst = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));
    return notifications.findByUserId(userId, PageRequest.of(page, size, newestFirst));
  }

  @Transactional(readOnly = true)
  long unread(UUID userId) {
    return notifications.countByUserIdAndReadAtIsNull(userId);
  }

  Notification markRead(UUID userId, UUID id) {
    Notification notification =
        notifications
            .findByIdAndUserId(id, userId)
            .orElseThrow(() ->
                new ProblemException(HttpStatus.NOT_FOUND, "This notification does not exist."));
    notification.markRead(now());
    return notification;
  }

  void markAllRead(UUID userId) {
    notifications.markAllRead(userId, now());
  }

  /** Removes what was told to a student or about them. */
  public void deleteOfStudent(UUID learnerId, @Nullable UUID userId) {
    notifications.deleteOfStudent(learnerId, userId);
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }
}
