package com.polspeak.classroom.assignment.application;

import com.polspeak.classroom.assignment.domain.LessonAssignment;
import com.polspeak.classroom.assignment.events.AssignmentPayload;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.common.events.EventPublisher;
import org.springframework.stereotype.Component;

@Component
class AssignmentAnnouncements {

  private final EventPublisher events;

  AssignmentAnnouncements(EventPublisher events) {
    this.events = events;
  }

  void publish(String type, LessonAssignment assignment, Student student) {
    events.publish(
        type,
        student.getId(),
        assignment.getOwnerId(),
        new AssignmentPayload(
            assignment.getLessonId(),
            assignment.getLessonTitle(),
            student.getId(),
            student.getUserId(),
            assignment.getOwnerId()));
  }
}
