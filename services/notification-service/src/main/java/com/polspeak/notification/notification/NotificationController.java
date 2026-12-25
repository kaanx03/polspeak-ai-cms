package com.polspeak.notification.notification;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.notification.api.NotificationsApi;
import com.polspeak.notification.api.model.NotificationDto;
import com.polspeak.notification.api.model.NotificationPageDto;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasAnyRole('TEACHER', 'STUDENT', 'ADMIN')")
class NotificationController implements NotificationsApi {

  private final NotificationService notifications;

  NotificationController(NotificationService notifications) {
    this.notifications = notifications;
  }

  @Override
  public ResponseEntity<NotificationPageDto> listNotifications(Integer page, Integer size) {
    UUID userId = CurrentUser.get().id();
    var found = notifications.list(userId, page, size);
    return ResponseEntity.ok(
        new NotificationPageDto(
            found.map(NotificationMapper::toDto).getContent(),
            page,
            size,
            found.getTotalElements(),
            notifications.unread(userId)));
  }

  @Override
  public ResponseEntity<NotificationDto> markNotificationRead(UUID id) {
    return ResponseEntity.ok(
        NotificationMapper.toDto(notifications.markRead(CurrentUser.get().id(), id)));
  }

  @Override
  public ResponseEntity<Void> markAllNotificationsRead() {
    notifications.markAllRead(CurrentUser.get().id());
    return ResponseEntity.noContent().build();
  }
}
