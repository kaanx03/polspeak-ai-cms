package com.polspeak.classroom.schedule.api;

import com.polspeak.classroom.api.LessonHistoryApi;
import com.polspeak.classroom.api.model.LessonHistoryEntryDto;
import com.polspeak.classroom.api.model.NewLessonHistoryEntryDto;
import com.polspeak.classroom.schedule.application.CreateLessonHistoryUseCase;
import com.polspeak.classroom.schedule.application.DeleteLessonHistoryUseCase;
import com.polspeak.classroom.schedule.application.ListLessonHistoryUseCase;
import com.polspeak.classroom.schedule.domain.LessonHistoryEntry;
import com.polspeak.common.web.CurrentUser;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasRole('TEACHER')")
class LessonHistoryController implements LessonHistoryApi {

  private final ListLessonHistoryUseCase list;
  private final CreateLessonHistoryUseCase create;
  private final DeleteLessonHistoryUseCase delete;

  LessonHistoryController(
      ListLessonHistoryUseCase list,
      CreateLessonHistoryUseCase create,
      DeleteLessonHistoryUseCase delete) {
    this.list = list;
    this.create = create;
    this.delete = delete;
  }

  @Override
  public ResponseEntity<List<LessonHistoryEntryDto>> listLessonHistory(
      UUID studentId, UUID groupId) {
    return ResponseEntity.ok(
        list.list(CurrentUser.get().id(), studentId, groupId).stream()
            .map(LessonHistoryController::dto)
            .toList());
  }

  @Override
  public ResponseEntity<LessonHistoryEntryDto> createLessonHistory(
      NewLessonHistoryEntryDto newLessonHistoryEntry) {
    var entry = create.create(CurrentUser.get().id(), newLessonHistoryEntry);
    return ResponseEntity.status(HttpStatus.CREATED).body(dto(entry));
  }

  @Override
  public ResponseEntity<Void> deleteLessonHistory(UUID lessonId, LocalDate date) {
    delete.delete(CurrentUser.get().id(), lessonId, date);
    return ResponseEntity.noContent().build();
  }

  private static LessonHistoryEntryDto dto(LessonHistoryEntry entry) {
    return new LessonHistoryEntryDto()
        .id(entry.getId())
        .studentId(entry.getStudentId())
        .groupId(entry.getGroupId())
        .lessonId(entry.getLessonId())
        .date(entry.getDate())
        .topic(entry.getTopic())
        .startTime(Objects.toString(entry.getStartTime(), null))
        .endTime(Objects.toString(entry.getEndTime(), null))
        .duration(entry.getDuration())
        .notes(entry.getNotes())
        .createdAt(entry.getCreatedAt());
  }
}
