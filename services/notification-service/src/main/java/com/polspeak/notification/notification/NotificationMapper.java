package com.polspeak.notification.notification;

import com.polspeak.notification.api.model.NotificationDto;
import com.polspeak.notification.api.model.NotificationTypeDto;

final class NotificationMapper {

  private NotificationMapper() {}

  static NotificationDto toDto(Notification notification) {
    return new NotificationDto(
        notification.getId(),
        NotificationTypeDto.valueOf(notification.getType().name()),
        notification.getTitle(),
        notification.getText(),
        notification.getLink(),
        notification.isRead(),
        notification.getCreatedAt());
  }
}
