package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.classroom.student.domain.StudentStatus;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListStudentsUseCase {

  private final StudentRepository students;

  ListStudentsUseCase(StudentRepository students) {
    this.students = students;
  }

  @Transactional(readOnly = true)
  public List<Student> list(
      UUID ownerId, @Nullable UUID groupId, @Nullable StudentStatus status) {
    return students.findByOwnerId(ownerId).stream()
        .filter(s -> groupId == null || groupId.equals(s.getGroupId()))
        .filter(s -> status == null || status == s.getStatus())
        .sorted(
            Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Student::getId))
        .toList();
  }
}
