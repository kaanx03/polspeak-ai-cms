package com.polspeak.ai.editor.api;

import com.polspeak.ai.api.EditorApi;
import com.polspeak.ai.api.model.BlockActionDto;
import com.polspeak.ai.api.model.BlockRequestDto;
import com.polspeak.ai.api.model.BlockResultDto;
import com.polspeak.ai.api.model.CefrLevelDto;
import com.polspeak.ai.api.model.LevelEstimateDto;
import com.polspeak.ai.api.model.LevelEstimateRequestDto;
import com.polspeak.ai.api.model.ModuleDto;
import com.polspeak.ai.api.model.RewriteRequestDto;
import com.polspeak.ai.editor.application.AskForModuleUseCase;
import com.polspeak.ai.editor.application.CreateBlockUseCase;
import com.polspeak.ai.editor.application.EstimateLevelUseCase;
import com.polspeak.ai.editor.application.RewriteModuleUseCase;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.common.web.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasRole('TEACHER')")
class EditorController implements EditorApi {

  private final CreateBlockUseCase create;
  private final RewriteModuleUseCase rewrite;
  private final EstimateLevelUseCase estimate;
  private final ModuleMapper modules;

  EditorController(
      CreateBlockUseCase create,
      RewriteModuleUseCase rewrite,
      EstimateLevelUseCase estimate,
      ModuleMapper modules) {
    this.create = create;
    this.rewrite = rewrite;
    this.estimate = estimate;
    this.modules = modules;
  }

  @Override
  public ResponseEntity<BlockResultDto> createBlock(BlockRequestDto request) {
    ModuleDto current = request.getModule();
    var suggestion =
        create.create(
            CurrentUser.get().id(),
            CefrLevel.valueOf(request.getLevel().name()),
            ModuleType.valueOf(request.getModuleType().name()),
            request.getAction() == BlockActionDto.FROM_TEXT,
            request.getSourceText(),
            current == null ? null : modules.toDomain(current));
    return result(suggestion);
  }

  @Override
  public ResponseEntity<BlockResultDto> rewriteModule(RewriteRequestDto request) {
    var suggestion =
        rewrite.rewrite(
            CurrentUser.get().id(),
            LessonPrompt.Task.valueOf(request.getAction().name()),
            CefrLevel.valueOf(request.getLevel().name()),
            modules.toDomain(request.getModule()));
    return result(suggestion);
  }

  @Override
  public ResponseEntity<LevelEstimateDto> estimateLevel(LevelEstimateRequestDto request) {
    var list = request.getModules();
    var found =
        estimate.estimate(
            request.getText(), list == null ? null : list.stream().map(modules::toDomain).toList());
    return ResponseEntity.ok(
        new LevelEstimateDto(CefrLevelDto.valueOf(found.level().name()), found.score()));
  }

  private ResponseEntity<BlockResultDto> result(AskForModuleUseCase.Suggestion suggestion) {
    var result = new BlockResultDto(modules.toDto(suggestion.module()));
    var estimated = suggestion.estimate();
    if (estimated != null) {
      result.setEstimatedLevel(CefrLevelDto.valueOf(estimated.level().name()));
    }
    return ResponseEntity.ok(result);
  }
}
