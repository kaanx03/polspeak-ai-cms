package com.polspeak.classroom.student.api;

import com.polspeak.classroom.api.model.CefrLevelDto;
import com.polspeak.classroom.api.model.GroupDto;
import com.polspeak.classroom.api.model.RecurringScheduleDto;
import com.polspeak.classroom.api.model.StudentDto;
import com.polspeak.classroom.api.model.StudentStatusDto;
import com.polspeak.classroom.api.model.WeekdayDto;
import com.polspeak.classroom.student.domain.Group;
import com.polspeak.classroom.student.domain.RecurringSchedule;
import com.polspeak.classroom.student.domain.Student;
import org.jspecify.annotations.Nullable;

final class StudentDtos {

  private StudentDtos() {}

  static StudentDto student(Student student, boolean withNotes) {
    var dto =
        new StudentDto()
            .id(student.getId())
            .name(student.getName())
            .initials(student.getInitials())
            .color(student.getColor())
            .level(CefrLevelDto.valueOf(student.getLevel().name()))
            .status(StudentStatusDto.valueOf(student.getStatus().name()))
            .groupId(student.getGroupId())
            .email(student.getEmail())
            .phone(student.getPhone())
            .parentName(student.getParentName())
            .parentEmail(student.getParentEmail())
            .parentPhone(student.getParentPhone())
            .recurringSchedule(schedule(student.getRecurringSchedule()))
            .topicsCovered(student.getTopicsCovered())
            .customTopics(student.getCustomTopics())
            .userId(student.getUserId())
            .createdAt(student.getCreatedAt())
            .updatedAt(student.getUpdatedAt());
    if (withNotes) {
      dto.notes(student.getNotes());
    }
    return dto;
  }

  static GroupDto group(Group group) {
    return new GroupDto()
        .id(group.getId())
        .name(group.getName())
        .level(CefrLevelDto.valueOf(group.getLevel().name()))
        .color(group.getColor())
        .description(group.getDescription())
        .recurringSchedule(schedule(group.getRecurringSchedule()))
        .notes(group.getNotes())
        .createdAt(group.getCreatedAt())
        .updatedAt(group.getUpdatedAt());
  }

  private static @Nullable RecurringScheduleDto schedule(@Nullable RecurringSchedule time) {
    if (time == null) {
      return null;
    }
    return new RecurringScheduleDto()
        .day(WeekdayDto.valueOf(time.day().name()))
        .startTime(time.startTime().toString())
        .endTime(time.endTime().toString())
        .duration(time.durationMinutes())
        .timeZone(time.timeZone());
  }
}
