package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.classroom.homework.events.HomeworkPayload;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.common.events.EventPublisher;
import org.springframework.stereotype.Component;

@Component
class HomeworkAnnouncements {

  private final StudentRepository students;
  private final EventPublisher events;

  HomeworkAnnouncements(StudentRepository students, EventPublisher events) {
    this.students = students;
    this.events = events;
  }

  void publish(String type, Homework homework) {
    Student student = students.findById(homework.getStudentId()).orElseThrow();
    events.publish(
        type,
        student.getId(),
        homework.getOwnerId(),
        new HomeworkPayload(
            homework.getId(),
            student.getId(),
            student.getUserId(),
            student.getName(),
            homework.getOwnerId(),
            homework.getTitle(),
            homework.getDueDate(),
            homework.getGrade()));
  }
}
