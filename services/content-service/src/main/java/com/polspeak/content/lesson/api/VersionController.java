package com.polspeak.content.lesson.api;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.content.api.VersionsApi;
import com.polspeak.content.api.model.BlockChangeDto;
import com.polspeak.content.api.model.FieldChangeDto;
import com.polspeak.content.api.model.LessonVersionDto;
import com.polspeak.content.api.model.TextRunDto;
import com.polspeak.content.api.model.VersionComparisonDto;
import com.polspeak.content.lesson.application.CompareVersionsUseCase;
import com.polspeak.content.lesson.application.ListVersionsUseCase;
import com.polspeak.content.lesson.application.VersionComparison;
import com.polspeak.content.lesson.domain.comparison.TextRun;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/** The saved versions of a lesson. */
@RestController
@PreAuthorize("hasRole('TEACHER')")
class VersionController implements VersionsApi {

  private final ListVersionsUseCase listVersions;
  private final CompareVersionsUseCase compareVersions;

  VersionController(ListVersionsUseCase listVersions, CompareVersionsUseCase compareVersions) {
    this.listVersions = listVersions;
    this.compareVersions = compareVersions;
  }

  @Override
  public ResponseEntity<List<LessonVersionDto>> listLessonVersions(UUID id) {
    return ResponseEntity.ok(
        listVersions.list(CurrentUser.get().id(), id).stream()
            .map(v ->
                new LessonVersionDto(v.getNumber(), v.getAiDraft(), v.getTitle(), v.getCreatedAt()))
            .toList());
  }

  @Override
  public ResponseEntity<VersionComparisonDto> compareLessonVersions(
      UUID id, Integer from, Integer to) {
    return ResponseEntity.ok(toDto(compareVersions.compare(CurrentUser.get().id(), id, from, to)));
  }

  private static VersionComparisonDto toDto(VersionComparison comparison) {
    var dto =
        new VersionComparisonDto(
            comparison.from(),
            comparison.to(),
            comparison.fields().stream()
                .map(f ->
                    new FieldChangeDto(
                        FieldChangeDto.FieldEnum.valueOf(f.field().name()), runs(f.text())))
                .toList(),
            comparison.modules().stream()
                .map(m ->
                    new BlockChangeDto(
                        m.moduleId(),
                        m.type(),
                        BlockChangeDto.ChangeEnum.valueOf(m.kind().name()),
                        runs(m.text())))
                .toList());
    comparison.aiDraftKept().ifPresent(dto::setAiDraftKept);
    return dto;
  }

  private static List<TextRunDto> runs(List<TextRun> text) {
    return text.stream()
        .map(r -> new TextRunDto(TextRunDto.ChangeEnum.valueOf(r.kind().name()), r.text()))
        .toList();
  }
}
