package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.classroom.homework.domain.HomeworkRepository;
import com.polspeak.classroom.student.application.StudentAccess;
import com.polspeak.common.web.CurrentUser;
import com.polspeak.common.web.ProblemException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** A teacher sees own homework, a student the homework for the own profile. */
@Component
class HomeworkAccess {

  private final HomeworkRepository homework;
  private final StudentAccess students;

  HomeworkAccess(HomeworkRepository homework, StudentAccess students) {
    this.homework = homework;
    this.students = students;
  }

  Homework visible(CurrentUser user, UUID homeworkId) {
    return (StudentAccess.isStudent(user)
            ? homework.findByIdAndStudentId(homeworkId, students.ofLogin(user.id()).getId())
            : homework.findByIdAndOwnerId(homeworkId, user.id()))
        .orElseThrow(
            () -> new ProblemException(HttpStatus.NOT_FOUND, "This homework does not exist."));
  }
}
