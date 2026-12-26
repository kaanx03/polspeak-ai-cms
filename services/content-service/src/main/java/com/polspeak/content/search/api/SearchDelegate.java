package com.polspeak.content.search.api;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.content.api.SearchApiDelegate;
import com.polspeak.content.api.model.LessonListItemDto;
import com.polspeak.content.lesson.api.LessonDtoMapper;
import com.polspeak.content.search.application.SearchLessonsUseCase;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@PreAuthorize("hasRole('TEACHER')")
class SearchDelegate implements SearchApiDelegate {

  private final SearchLessonsUseCase searchLessons;
  private final LessonDtoMapper mapper;

  SearchDelegate(SearchLessonsUseCase searchLessons, LessonDtoMapper mapper) {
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
