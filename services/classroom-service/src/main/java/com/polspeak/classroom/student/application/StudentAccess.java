package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.Group;
import com.polspeak.classroom.student.domain.GroupRepository;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.common.web.CurrentUser;
import com.polspeak.common.web.ProblemException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Finds students and groups the caller may see; everything else does not exist for the caller. */
@Component
public class StudentAccess {

  private final StudentRepository students;
  private final GroupRepository groups;

  StudentAccess(StudentRepository students, GroupRepository groups) {
    this.students = students;
    this.groups = groups;
  }

  public Student ofTeacher(UUID ownerId, UUID studentId) {
    return students.findByIdAndOwnerId(studentId, ownerId).orElseThrow(StudentAccess::noStudent);
  }

  /** The profile of a signed-in student. */
  public Student ofLogin(UUID userId) {
    return students.findByUserId(userId).orElseThrow(StudentAccess::noStudent);
  }

  /** A teacher sees own students, a student only the own profile. */
  public Student visible(CurrentUser user, UUID studentId) {
    if (!isStudent(user)) {
      return ofTeacher(user.id(), studentId);
    }
    Student own = ofLogin(user.id());
    if (!own.getId().equals(studentId)) {
      throw noStudent();
    }
    return own;
  }

  public Group groupOfTeacher(UUID ownerId, UUID groupId) {
    return groups
        .findByIdAndOwnerId(groupId, ownerId)
        .orElseThrow(
            () -> new ProblemException(HttpStatus.NOT_FOUND, "This group does not exist."));
  }

  public static boolean isStudent(CurrentUser user) {
    return "STUDENT".equals(user.role());
  }

  private static ProblemException noStudent() {
    return new ProblemException(HttpStatus.NOT_FOUND, "This student does not exist.");
  }
}
