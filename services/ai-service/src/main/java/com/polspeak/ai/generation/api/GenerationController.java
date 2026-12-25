package com.polspeak.ai.generation.api;

import com.polspeak.ai.api.GenerationsApi;
import com.polspeak.ai.api.model.CefrLevelDto;
import com.polspeak.ai.api.model.GenerationDto;
import com.polspeak.ai.api.model.GenerationPageDto;
import com.polspeak.ai.api.model.GenerationRequestDto;
import com.polspeak.ai.api.model.GenerationStatusDto;
import com.polspeak.ai.api.model.GenerationStepDto;
import com.polspeak.ai.api.model.LessonLengthDto;
import com.polspeak.ai.api.model.TextModuleTypeDto;
import com.polspeak.ai.generation.application.GetGenerationUseCase;
import com.polspeak.ai.generation.application.ListGenerationsUseCase;
import com.polspeak.ai.generation.application.RequestGenerationUseCase;
import com.polspeak.ai.generation.application.RetryGenerationUseCase;
import com.polspeak.ai.generation.domain.GenerationJob;
import com.polspeak.ai.generation.domain.GenerationSettings;
import com.polspeak.ai.generation.domain.GenerationStatus;
import com.polspeak.ai.generation.domain.LessonLength;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.common.web.CurrentUser;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasRole('TEACHER')")
class GenerationController implements GenerationsApi {

  private final RequestGenerationUseCase request;
  private final RetryGenerationUseCase retry;
  private final GetGenerationUseCase get;
  private final ListGenerationsUseCase list;

  GenerationController(
      RequestGenerationUseCase request,
      RetryGenerationUseCase retry,
      GetGenerationUseCase get,
      ListGenerationsUseCase list) {
    this.request = request;
    this.retry = retry;
    this.get = get;
    this.list = list;
  }

  @Override
  public ResponseEntity<GenerationDto> createGeneration(GenerationRequestDto body) {
    var settings =
        new GenerationSettings(
            CefrLevel.valueOf(body.getLevel().name()),
            body.getTopicId(),
            LessonLength.valueOf(body.getLength().name()),
            body.getModuleTypes().stream().map(t -> ModuleType.valueOf(t.name())).toList(),
            body.getNote());
    return accepted(request.request(CurrentUser.get().id(), settings));
  }

  @Override
  public ResponseEntity<GenerationDto> retryGeneration(UUID id) {
    return accepted(retry.retry(CurrentUser.get().id(), id));
  }

  @Override
  public ResponseEntity<GenerationDto> getGeneration(UUID id) {
    return ResponseEntity.ok(toDto(get.get(CurrentUser.get().id(), id)));
  }

  @Override
  public ResponseEntity<GenerationPageDto> listGenerations(
      @Nullable GenerationStatusDto status, Integer page, Integer size) {
    var found =
        list.list(
            CurrentUser.get().id(),
            status == null ? null : GenerationStatus.valueOf(status.name()),
            page,
            size);
    return ResponseEntity.ok(
        new GenerationPageDto(
            found.map(GenerationController::toDto).getContent(),
            page,
            size,
            found.getTotalElements()));
  }

  private static ResponseEntity<GenerationDto> accepted(GenerationJob job) {
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(toDto(job));
  }

  private static GenerationDto toDto(GenerationJob job) {
    var settings = job.settings();
    var dto =
        new GenerationDto(
            job.getId(),
            CefrLevelDto.valueOf(settings.level().name()),
            settings.topicId(),
            LessonLengthDto.valueOf(settings.length().name()),
            settings.moduleTypes().stream().map(t -> TextModuleTypeDto.valueOf(t.name())).toList(),
            GenerationStatusDto.valueOf(job.getStatus().name()),
            GenerationStepDto.valueOf(job.getStep().name()),
            job.getAttempts(),
            job.getCreatedAt(),
            job.getUpdatedAt());
    if (job.getTopicTitle() != null) {
      dto.topicTitle(job.getTopicTitle());
    }
    if (settings.note() != null) {
      dto.note(settings.note());
    }
    if (job.getFailureReason() != null) {
      dto.failureReason(job.getFailureReason());
    }
    if (job.getLessonId() != null) {
      dto.lessonId(job.getLessonId());
    }
    return dto;
  }
}
