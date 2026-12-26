package com.polspeak.content.lesson.api;

import com.polspeak.content.api.model.CefrLevelDto;
import com.polspeak.content.api.model.LessonDto;
import com.polspeak.content.api.model.LessonListItemDto;
import com.polspeak.content.api.model.LessonOriginDto;
import com.polspeak.content.api.model.LessonStatusDto;
import com.polspeak.content.lesson.application.LessonDetails;
import com.polspeak.content.lesson.application.ModuleMapper;
import org.springframework.stereotype.Component;

@Component
public class LessonDtoMapper {

  private final ModuleMapper modules;

  LessonDtoMapper(ModuleMapper modules) {
    this.modules = modules;
  }

  LessonDto toDto(LessonDetails details) {
    var lesson = details.lesson();
    return new LessonDto(
            lesson.id(),
            CefrLevelDto.valueOf(lesson.level().name()),
            lesson.title(),
            lesson.description(),
            LessonStatusDto.valueOf(lesson.status().name()),
            LessonOriginDto.valueOf(lesson.origin().name()),
            lesson.position(),
            modules.toApi(lesson.modules()),
            lesson.version(),
            lesson.createdAt(),
            lesson.updatedAt())
        .topicId(lesson.topicId())
        .topicTitle(details.topicTitle());
  }

  public LessonListItemDto toListItem(LessonDetails details) {
    var lesson = details.lesson();
    return new LessonListItemDto(
            lesson.id(),
            CefrLevelDto.valueOf(lesson.level().name()),
            lesson.title(),
            lesson.description(),
            LessonStatusDto.valueOf(lesson.status().name()),
            LessonOriginDto.valueOf(lesson.origin().name()),
            lesson.position(),
            lesson.modules().size(),
            lesson.version(),
            lesson.createdAt(),
            lesson.updatedAt())
        .topicId(lesson.topicId())
        .topicTitle(details.topicTitle());
  }
}
