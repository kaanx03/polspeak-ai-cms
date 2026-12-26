package com.polspeak.classroom.student.domain;

import java.util.UUID;

/** Data of another area that belongs to one student and goes when the student is deleted. */
public interface StudentData {

  void eraseStudent(UUID studentId);
}
