package com.polspeak.classroom.homework.api;

import com.polspeak.classroom.api.HomeworkApi;
import com.polspeak.classroom.api.model.GradeDto;
import com.polspeak.classroom.api.model.HomeworkDto;
import com.polspeak.classroom.api.model.HomeworkFileDto;
import com.polspeak.classroom.api.model.HomeworkLinkDto;
import com.polspeak.classroom.api.model.HomeworkStatusDto;
import com.polspeak.classroom.api.model.HomeworkTypeDto;
import com.polspeak.classroom.api.model.HomeworkUpdateDto;
import com.polspeak.classroom.api.model.NewHomeworkDto;
import com.polspeak.classroom.api.model.SubmissionDto;
import com.polspeak.classroom.homework.application.CreateHomeworkUseCase;
import com.polspeak.classroom.homework.application.DeleteHomeworkUseCase;
import com.polspeak.classroom.homework.application.GetHomeworkUseCase;
import com.polspeak.classroom.homework.application.GradeHomeworkUseCase;
import com.polspeak.classroom.homework.application.ListHomeworkUseCase;
import com.polspeak.classroom.homework.application.SubmitHomeworkUseCase;
import com.polspeak.classroom.homework.application.UpdateHomeworkUseCase;
import com.polspeak.classroom.homework.application.WithdrawHomeworkUseCase;
import com.polspeak.classroom.homework.domain.Attachment;
import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.classroom.homework.domain.HomeworkStatus;
import com.polspeak.common.web.CurrentUser;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HomeworkController implements HomeworkApi {

  private final ListHomeworkUseCase list;
  private final GetHomeworkUseCase get;
  private final CreateHomeworkUseCase create;
  private final UpdateHomeworkUseCase update;
  private final DeleteHomeworkUseCase delete;
  private final SubmitHomeworkUseCase submit;
  private final WithdrawHomeworkUseCase withdraw;
  private final GradeHomeworkUseCase grade;

  HomeworkController(
      ListHomeworkUseCase list,
      GetHomeworkUseCase get,
      CreateHomeworkUseCase create,
      UpdateHomeworkUseCase update,
      DeleteHomeworkUseCase delete,
      SubmitHomeworkUseCase submit,
      WithdrawHomeworkUseCase withdraw,
      GradeHomeworkUseCase grade) {
    this.list = list;
    this.get = get;
    this.create = create;
    this.update = update;
    this.delete = delete;
    this.submit = submit;
    this.withdraw = withdraw;
    this.grade = grade;
  }

  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<List<HomeworkDto>> listHomework(
      UUID studentId, HomeworkStatusDto status) {
    var wanted = status == null ? null : HomeworkStatus.valueOf(status.name());
    return ResponseEntity.ok(
        list.list(CurrentUser.get(), studentId, wanted).stream()
            .map(HomeworkController::dto)
            .toList());
  }

  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<HomeworkDto> getHomework(UUID id) {
    return ResponseEntity.ok(dto(get.get(CurrentUser.get(), id)));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<HomeworkDto> createHomework(NewHomeworkDto newHomework) {
    var homework = create.create(CurrentUser.get().id(), newHomework);
    return ResponseEntity.status(HttpStatus.CREATED).body(dto(homework));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<HomeworkDto> updateHomework(UUID id, HomeworkUpdateDto homeworkUpdate) {
    return ResponseEntity.ok(dto(update.update(CurrentUser.get(), id, homeworkUpdate)));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<Void> deleteHomework(UUID id) {
    delete.delete(CurrentUser.get(), id);
    return ResponseEntity.noContent().build();
  }

  @Override
  @PreAuthorize("hasRole('STUDENT')")
  public ResponseEntity<HomeworkDto> submitHomework(UUID id, SubmissionDto submission) {
    return ResponseEntity.ok(dto(submit.submit(CurrentUser.get(), id, submission)));
  }

  @Override
  @PreAuthorize("hasRole('STUDENT')")
  public ResponseEntity<HomeworkDto> retractHomework(UUID id) {
    return ResponseEntity.ok(dto(withdraw.withdraw(CurrentUser.get(), id)));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<HomeworkDto> gradeHomework(UUID id, GradeDto body) {
    return ResponseEntity.ok(dto(grade.grade(CurrentUser.get(), id, body.getGrade())));
  }

  private static HomeworkDto dto(Homework homework) {
    return new HomeworkDto()
        .id(homework.getId())
        .studentId(homework.getStudentId())
        .title(homework.getTitle())
        .description(homework.getDescription())
        .type(HomeworkTypeDto.valueOf(homework.getType().name()))
        .teacherFiles(files(homework.getTeacherFiles()))
        .teacherLinks(
            homework.getTeacherLinks().stream()
                .map(l -> new HomeworkLinkDto().label(l.label()).url(l.url()))
                .toList())
        .lessonContentId(homework.getLessonContentId())
        .dueDate(homework.getDueDate())
        .status(HomeworkStatusDto.valueOf(homework.getStatus().name()))
        .studentFiles(files(homework.getStudentFiles()))
        .studentNote(homework.getStudentNote())
        .grade(homework.getGrade())
        .submittedAt(homework.getSubmittedAt())
        .createdAt(homework.getCreatedAt());
  }

  private static List<HomeworkFileDto> files(List<Attachment> files) {
    return files.stream()
        .map(f -> new HomeworkFileDto().name(f.name()).url(f.url()))
        .toList();
  }
}
