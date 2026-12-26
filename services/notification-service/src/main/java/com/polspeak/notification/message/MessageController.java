package com.polspeak.notification.message;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.notification.api.MessagesApi;
import com.polspeak.notification.api.model.ConversationDto;
import com.polspeak.notification.api.model.MessageDto;
import com.polspeak.notification.api.model.MessageFileDto;
import com.polspeak.notification.api.model.MessagePageDto;
import com.polspeak.notification.api.model.NewMessageDto;
import com.polspeak.notification.api.model.UnreadCountDto;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
class MessageController implements MessagesApi {

  private final MessageService messages;

  MessageController(MessageService messages) {
    this.messages = messages;
  }

  @Override
  public ResponseEntity<MessagePageDto> listMessages(UUID studentId, Integer page, Integer size) {
    var found = messages.list(CurrentUser.get(), studentId, page, size);
    return ResponseEntity.ok(
        new MessagePageDto(
            found.map(MessageMapper::toDto).getContent(), page, size, found.getTotalElements()));
  }

  @Override
  public ResponseEntity<MessageDto> sendMessage(NewMessageDto request) {
    List<MessageFileDto> files = Objects.requireNonNullElse(request.getFiles(), List.of());
    Message sent =
        messages.send(
            CurrentUser.get(),
            request.getStudentId(),
            Objects.requireNonNullElse(request.getText(), ""),
            files.stream().map(f -> new MessageFile(f.getName(), f.getUrl())).toList());
    return ResponseEntity.status(HttpStatus.CREATED).body(MessageMapper.toDto(sent));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<List<MessageDto>> listLatestMessages() {
    return ResponseEntity.ok(
        messages.latestOfTeacher(CurrentUser.get().id()).stream()
            .map(MessageMapper::toDto)
            .toList());
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<Void> clearConversation(UUID studentId) {
    messages.clear(CurrentUser.get(), studentId);
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<Void> markMessagesRead(ConversationDto conversation) {
    messages.markRead(CurrentUser.get(), conversation.getStudentId());
    return ResponseEntity.noContent().build();
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<Map<String, Long>> getUnreadCounts() {
    return ResponseEntity.ok(messages.unreadOfTeacher(CurrentUser.get().id()));
  }

  @Override
  public ResponseEntity<UnreadCountDto> getUnreadCount(UUID studentId) {
    return ResponseEntity.ok(new UnreadCountDto(messages.unread(CurrentUser.get(), studentId)));
  }
}
