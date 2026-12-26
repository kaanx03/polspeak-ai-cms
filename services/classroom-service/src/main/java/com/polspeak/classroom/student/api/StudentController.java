package com.polspeak.classroom.student.api;

import com.polspeak.classroom.api.StudentsApi;
import com.polspeak.classroom.api.model.NewStudentAccountDto;
import com.polspeak.classroom.api.model.NewStudentDto;
import com.polspeak.classroom.api.model.StudentAccountDto;
import com.polspeak.classroom.api.model.StudentDto;
import com.polspeak.classroom.api.model.StudentStatusDto;
import com.polspeak.classroom.api.model.StudentUpdateDto;
import com.polspeak.classroom.student.application.CreateStudentAccountUseCase;
import com.polspeak.classroom.student.application.CreateStudentUseCase;
import com.polspeak.classroom.student.application.DeleteStudentUseCase;
import com.polspeak.classroom.student.application.GetStudentByUserUseCase;
import com.polspeak.classroom.student.application.GetStudentUseCase;
import com.polspeak.classroom.student.application.ListStudentsUseCase;
import com.polspeak.classroom.student.application.StudentAccess;
import com.polspeak.classroom.student.application.UpdateStudentUseCase;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentStatus;
import com.polspeak.common.web.CurrentUser;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
class StudentController implements StudentsApi {

  private final ListStudentsUseCase list;
  private final GetStudentUseCase get;
  private final GetStudentByUserUseCase getByUser;
  private final CreateStudentUseCase create;
  private final UpdateStudentUseCase update;
  private final DeleteStudentUseCase delete;
  private final CreateStudentAccountUseCase createAccount;

  StudentController(
      ListStudentsUseCase list,
      GetStudentUseCase get,
      GetStudentByUserUseCase getByUser,
      CreateStudentUseCase create,
      UpdateStudentUseCase update,
      DeleteStudentUseCase delete,
      CreateStudentAccountUseCase createAccount) {
    this.list = list;
    this.get = get;
    this.getByUser = getByUser;
    this.create = create;
    this.update = update;
    this.delete = delete;
    this.createAccount = createAccount;
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<List<StudentDto>> listStudents(UUID groupId, StudentStatusDto status) {
    var wanted = status == null ? null : StudentStatus.valueOf(status.name());
    return ResponseEntity.ok(
        list.list(CurrentUser.get().id(), groupId, wanted).stream()
            .map(s -> StudentDtos.student(s, true))
            .toList());
  }

  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<StudentDto> getStudent(UUID id) {
    CurrentUser user = CurrentUser.get();
    return ResponseEntity.ok(dto(user, get.get(user, id)));
  }

  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<StudentDto> getStudentByUser(UUID userId) {
    CurrentUser user = CurrentUser.get();
    return ResponseEntity.ok(dto(user, getByUser.get(user, userId)));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<StudentDto> createStudent(NewStudentDto newStudent) {
    Student student = create.create(CurrentUser.get().id(), newStudent);
    return ResponseEntity.status(HttpStatus.CREATED).body(StudentDtos.student(student, true));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<StudentDto> updateStudent(UUID id, StudentUpdateDto studentUpdate) {
    Student student = update.update(CurrentUser.get().id(), id, studentUpdate);
    return ResponseEntity.ok(StudentDtos.student(student, true));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<Void> deleteStudent(UUID id) {
    delete.delete(CurrentUser.get().id(), id);
    return ResponseEntity.noContent().build();
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<StudentAccountDto> createStudentAccount(
      UUID id, NewStudentAccountDto newStudentAccount) {
    var account =
        createAccount.create(
            CurrentUser.get().id(),
            id,
            newStudentAccount.getEmail(),
            newStudentAccount.getPassword());
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new StudentAccountDto().userId(account.userId()).email(account.email()));
  }

  private static StudentDto dto(CurrentUser user, Student student) {
    return StudentDtos.student(student, !StudentAccess.isStudent(user));
  }
}
