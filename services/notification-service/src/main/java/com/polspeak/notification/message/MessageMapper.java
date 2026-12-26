package com.polspeak.notification.message;

import com.polspeak.notification.api.model.MessageDto;
import com.polspeak.notification.api.model.MessageFileDto;
import com.polspeak.notification.api.model.MessageSenderDto;

final class MessageMapper {

  private MessageMapper() {}

  static MessageDto toDto(Message message) {
    var dto =
        new MessageDto(
            message.getId(),
            message.getLearnerId(),
            MessageSenderDto.valueOf(message.getSender().name()),
            message.getText(),
            message.getFiles().stream().map(f -> new MessageFileDto(f.name(), f.url())).toList(),
            message.getCreatedAt());
    dto.setReadAt(message.getReadAt());
    return dto;
  }
}
