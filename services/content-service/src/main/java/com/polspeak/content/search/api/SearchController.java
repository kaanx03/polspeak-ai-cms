package com.polspeak.content.search.api;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.content.api.SearchApi;
import com.polspeak.content.api.model.LessonListItemDto;
import com.polspeak.content.lesson.api.LessonDtoMapper;
import com.polspeak.content.search.application.SearchLessonsUseCase;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasRole('TEACHER')")
class SearchController implements SearchApi {

  private final SearchLessonsUseCase searchLessons;
  private final LessonDtoMapper mapper;

  SearchController(SearchLessonsUseCase searchLessons, LessonDtoMapper mapper) {
    this.searchLessons = searchLessons;
    this.mapper = mapper;
  }

  @Override
  public ResponseEntity<List<LessonListItemDto>> searchLessons(String q, Integer limit) {
    return ResponseEntity.ok(
        searchLessons.search(CurrentUser.get().id(), q, limit).stream()
            .map(mapper::toListItem)
            .toList());
  }
}
