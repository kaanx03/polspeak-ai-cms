package com.polspeak.content.lesson.api;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.content.api.LessonsApi;
import com.polspeak.content.api.model.CefrLevelDto;
import com.polspeak.content.api.model.LessonDto;
import com.polspeak.content.api.model.LessonPageDto;
import com.polspeak.content.api.model.LessonPositionDto;
import com.polspeak.content.api.model.LessonStatusDto;
import com.polspeak.content.api.model.LessonUpdateDto;
import com.polspeak.content.api.model.NewLessonDto;
import com.polspeak.content.api.model.VersionReferenceDto;
import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.application.ArchiveLessonUseCase;
import com.polspeak.content.lesson.application.CreateLessonUseCase;
import com.polspeak.content.lesson.application.DeleteLessonUseCase;
import com.polspeak.content.lesson.application.GetLessonUseCase;
import com.polspeak.content.lesson.application.LessonEdit;
import com.polspeak.content.lesson.application.LessonMove;
import com.polspeak.content.lesson.application.LessonQuery;
import com.polspeak.content.lesson.application.ListLessonsUseCase;
import com.polspeak.content.lesson.application.ModuleMapper;
import com.polspeak.content.lesson.application.PublishLessonUseCase;
import com.polspeak.content.lesson.application.ReorderLessonsUseCase;
import com.polspeak.content.lesson.application.RestoreLessonUseCase;
import com.polspeak.content.lesson.application.UnpublishLessonUseCase;
import com.polspeak.content.lesson.application.UpdateLessonUseCase;
import com.polspeak.content.lesson.domain.LessonContent;
import com.polspeak.content.lesson.domain.LessonStatus;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/** Lessons: everything for their teacher, and reading for assigned students. */
@RestController
@PreAuthorize("hasRole('TEACHER')")
class LessonController implements LessonsApi {

  private final ListLessonsUseCase listLessons;
  private final GetLessonUseCase getLesson;
  private final CreateLessonUseCase createLesson;
  private final UpdateLessonUseCase updateLesson;
  private final DeleteLessonUseCase deleteLesson;
  private final PublishLessonUseCase publishLesson;
  private final UnpublishLessonUseCase unpublishLesson;
  private final ArchiveLessonUseCase archiveLesson;
  private final RestoreLessonUseCase restoreLesson;
  private final ReorderLessonsUseCase reorderLessons;
  private final LessonDtoMapper mapper;
  private final ModuleMapper modules;

  LessonController(
      ListLessonsUseCase listLessons,
      GetLessonUseCase getLesson,
      CreateLessonUseCase createLesson,
      UpdateLessonUseCase updateLesson,
      DeleteLessonUseCase deleteLesson,
      PublishLessonUseCase publishLesson,
      UnpublishLessonUseCase unpublishLesson,
      ArchiveLessonUseCase archiveLesson,
      RestoreLessonUseCase restoreLesson,
      ReorderLessonsUseCase reorderLessons,
      LessonDtoMapper mapper,
      ModuleMapper modules) {
    this.listLessons = listLessons;
    this.getLesson = getLesson;
    this.createLesson = createLesson;
    this.updateLesson = updateLesson;
    this.deleteLesson = deleteLesson;
    this.publishLesson = publishLesson;
    this.unpublishLesson = unpublishLesson;
    this.archiveLesson = archiveLesson;
    this.restoreLesson = restoreLesson;
    this.reorderLessons = reorderLessons;
    this.mapper = mapper;
    this.modules = modules;
  }

  @Override
  public ResponseEntity<LessonPageDto> listLessons(
      @Nullable CefrLevelDto level,
      @Nullable UUID topicId,
      @Nullable LessonStatusDto status,
      Integer page,
      Integer size) {
    var found =
        listLessons.list(
            CurrentUser.get().id(),
            new LessonQuery(
                level(level),
                topicId,
                status == null ? null : LessonStatus.valueOf(status.name()),
                page,
                size));
    return ResponseEntity.ok(
        new LessonPageDto(
            found.items().stream().map(mapper::toListItem).toList(),
            found.page(),
            found.size(),
            found.total()));
  }

  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<LessonDto> getLesson(UUID id) {
    return ResponseEntity.ok(mapper.toDto(getLesson.get(CurrentUser.get(), id)));
  }

  @Override
  public ResponseEntity<LessonDto> createLesson(NewLessonDto request) {
    String description = request.getDescription();
    var content =
        new LessonContent(
            CefrLevel.valueOf(request.getLevel().name()),
            request.getTitle(),
            description == null ? "" : description,
            request.getTopicId().orElse(null),
            modules.toDomain(Objects.requireNonNullElse(request.getModules(), List.of())));
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(mapper.toDto(createLesson.create(CurrentUser.get().id(), content)));
  }

  @Override
  public ResponseEntity<LessonDto> updateLesson(UUID id, LessonUpdateDto request) {
    var sent = request.getModules();
    var edit =
        new LessonEdit(
            request.getVersion(),
            level(request.getLevel()),
            request.getTitle(),
            request.getDescription(),
            request.getTopicId().isPresent(),
            request.getTopicId().orElse(null),
            sent.isPresent()
                ? modules.toDomain(Objects.requireNonNullElse(sent.get(), List.of()))
                : null);
    return ResponseEntity.ok(mapper.toDto(updateLesson.update(CurrentUser.get().id(), id, edit)));
  }

  @Override
  public ResponseEntity<Void> deleteLesson(UUID id) {
    deleteLesson.delete(CurrentUser.get().id(), id);
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<LessonDto> publishLesson(UUID id, VersionReferenceDto request) {
    return ResponseEntity.ok(
        mapper.toDto(publishLesson.publish(CurrentUser.get().id(), id, request.getVersion())));
  }

  @Override
  public ResponseEntity<LessonDto> unpublishLesson(UUID id, VersionReferenceDto request) {
    return ResponseEntity.ok(
        mapper.toDto(unpublishLesson.unpublish(CurrentUser.get().id(), id, request.getVersion())));
  }

  @Override
  public ResponseEntity<LessonDto> archiveLesson(UUID id, VersionReferenceDto request) {
    return ResponseEntity.ok(
        mapper.toDto(archiveLesson.archive(CurrentUser.get().id(), id, request.getVersion())));
  }

  @Override
  public ResponseEntity<LessonDto> restoreLesson(UUID id, VersionReferenceDto request) {
    return ResponseEntity.ok(
        mapper.toDto(restoreLesson.restore(CurrentUser.get().id(), id, request.getVersion())));
  }

  @Override
  public ResponseEntity<Void> reorderLessons(List<LessonPositionDto> request) {
    reorderLessons.reorder(
        CurrentUser.get().id(),
        request.stream().map(p -> new LessonMove(p.getId(), p.getPosition())).toList());
    return ResponseEntity.noContent().build();
  }

  private static @Nullable CefrLevel level(@Nullable CefrLevelDto level) {
    return level == null ? null : CefrLevel.valueOf(level.name());
  }
}
