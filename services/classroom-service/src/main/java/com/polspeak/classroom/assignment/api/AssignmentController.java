package com.polspeak.classroom.assignment.api;

import com.polspeak.classroom.api.AssignmentsApi;
import com.polspeak.classroom.api.model.AssignmentDto;
import com.polspeak.classroom.api.model.NewAssignmentDto;
import com.polspeak.classroom.assignment.application.AssignLessonUseCase;
import com.polspeak.classroom.assignment.application.ListAssignmentsUseCase;
import com.polspeak.classroom.assignment.application.UnassignLessonUseCase;
import com.polspeak.classroom.assignment.domain.LessonAssignment;
import com.polspeak.common.web.CurrentUser;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AssignmentController implements AssignmentsApi {

  private final ListAssignmentsUseCase list;
  private final AssignLessonUseCase assign;
  private final UnassignLessonUseCase unassign;

  AssignmentController(
      ListAssignmentsUseCase list, AssignLessonUseCase assign, UnassignLessonUseCase unassign) {
    this.list = list;
    this.assign = assign;
    this.unassign = unassign;
  }

  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<List<AssignmentDto>> listAssignments(UUID studentId, UUID lessonId) {
    return ResponseEntity.ok(
        list.list(CurrentUser.get(), studentId, lessonId).stream()
            .map(AssignmentController::dto)
            .toList());
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<AssignmentDto> assignLesson(NewAssignmentDto newAssignment) {
    return ResponseEntity.ok(
        dto(
            assign.assign(
                CurrentUser.get().id(),
                newAssignment.getStudentId(),
                newAssignment.getLessonContentId())));
  }

  @Override
  @PreAuthorize("hasRole('TEACHER')")
  public ResponseEntity<Void> unassignLesson(UUID lessonId, UUID studentId) {
    unassign.unassign(CurrentUser.get().id(), studentId, lessonId);
    return ResponseEntity.noContent().build();
  }

  private static AssignmentDto dto(LessonAssignment assignment) {
    return new AssignmentDto()
        .id(assignment.getId())
        .lessonContentId(assignment.getLessonId())
        .studentId(assignment.getStudentId())
        .sharedAt(assignment.getSharedAt())
        .available(assignment.isAvailable());
  }
}
