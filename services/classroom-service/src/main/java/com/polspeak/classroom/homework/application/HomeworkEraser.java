package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.homework.domain.HomeworkRepository;
import com.polspeak.classroom.student.domain.StudentData;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class HomeworkEraser implements StudentData {

  private final HomeworkRepository homework;

  HomeworkEraser(HomeworkRepository homework) {
    this.homework = homework;
  }

  @Override
  public void eraseStudent(UUID studentId) {
    homework.deleteAll(homework.findByStudentId(studentId));
  }
}
