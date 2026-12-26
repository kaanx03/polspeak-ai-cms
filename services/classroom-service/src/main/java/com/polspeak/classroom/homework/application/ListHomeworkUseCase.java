package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.classroom.homework.domain.HomeworkRepository;
import com.polspeak.classroom.homework.domain.HomeworkStatus;
import com.polspeak.classroom.student.application.StudentAccess;
import com.polspeak.common.web.CurrentUser;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListHomeworkUseCase {

  private final HomeworkRepository homework;
  private final StudentAccess students;

  ListHomeworkUseCase(HomeworkRepository homework, StudentAccess students) {
    this.homework = homework;
    this.students = students;
  }

  @Transactional(readOnly = true)
  public List<Homework> list(
      CurrentUser user, @Nullable UUID studentId, @Nullable HomeworkStatus status) {
    Set<HomeworkStatus> wanted =
        status == null ? EnumSet.allOf(HomeworkStatus.class) : EnumSet.of(status);
    UUID student = studentId;
    if (StudentAccess.isStudent(user)) {
      student =
          studentId == null
              ? students.ofLogin(user.id()).getId()
              : students.visible(user, studentId).getId();
    } else if (studentId != null) {
      students.ofTeacher(user.id(), studentId);
    }
    return student == null
        ? homework.findTop1000ByOwnerIdAndStatusInOrderByCreatedAtDesc(user.id(), wanted)
        : homework.findTop1000ByStudentIdAndStatusInOrderByCreatedAtDesc(student, wanted);
  }
}
