package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.LessonHistoryEntry;
import com.polspeak.classroom.schedule.domain.LessonHistoryRepository;
import com.polspeak.classroom.student.application.StudentAccess;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListLessonHistoryUseCase {

  private final LessonHistoryRepository history;
  private final StudentAccess access;

  ListLessonHistoryUseCase(LessonHistoryRepository history, StudentAccess access) {
    this.history = history;
    this.access = access;
  }

  @Transactional(readOnly = true)
  public List<LessonHistoryEntry> list(
      UUID ownerId, @Nullable UUID studentId, @Nullable UUID groupId) {
    if (groupId != null) {
      access.groupOfTeacher(ownerId, groupId);
    }
    if (studentId != null) {
      access.ofTeacher(ownerId, studentId);
      return history.findTop2000ByStudentIdOrderByDateDescCreatedAtDesc(studentId).stream()
          .filter(e -> groupId == null || groupId.equals(e.getGroupId()))
          .toList();
    }
    return groupId != null
        ? history.findTop2000ByGroupIdOrderByDateDescCreatedAtDesc(groupId)
        : history.findTop2000ByOwnerIdOrderByDateDescCreatedAtDesc(ownerId);
  }
}
