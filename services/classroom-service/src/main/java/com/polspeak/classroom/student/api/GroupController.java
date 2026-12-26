package com.polspeak.classroom.student.api;

import com.polspeak.classroom.api.GroupsApi;
import com.polspeak.classroom.api.model.GroupDto;
import com.polspeak.classroom.api.model.GroupUpdateDto;
import com.polspeak.classroom.api.model.NewGroupDto;
import com.polspeak.classroom.student.application.CreateGroupUseCase;
import com.polspeak.classroom.student.application.DeleteGroupUseCase;
import com.polspeak.classroom.student.application.GetGroupUseCase;
import com.polspeak.classroom.student.application.ListGroupsUseCase;
import com.polspeak.classroom.student.application.UpdateGroupUseCase;
import com.polspeak.common.web.CurrentUser;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasRole('TEACHER')")
class GroupController implements GroupsApi {

  private final ListGroupsUseCase list;
  private final GetGroupUseCase get;
  private final CreateGroupUseCase create;
  private final UpdateGroupUseCase update;
  private final DeleteGroupUseCase delete;

  GroupController(
      ListGroupsUseCase list,
      GetGroupUseCase get,
      CreateGroupUseCase create,
      UpdateGroupUseCase update,
      DeleteGroupUseCase delete) {
    this.list = list;
    this.get = get;
    this.create = create;
    this.update = update;
    this.delete = delete;
  }

  @Override
  public ResponseEntity<List<GroupDto>> listGroups() {
    return ResponseEntity.ok(
        list.list(CurrentUser.get().id()).stream().map(StudentDtos::group).toList());
  }

  @Override
  public ResponseEntity<GroupDto> getGroup(UUID id) {
    return ResponseEntity.ok(StudentDtos.group(get.get(CurrentUser.get().id(), id)));
  }

  @Override
  public ResponseEntity<GroupDto> createGroup(NewGroupDto newGroup) {
    var group = create.create(CurrentUser.get().id(), newGroup);
    return ResponseEntity.status(HttpStatus.CREATED).body(StudentDtos.group(group));
  }

  @Override
  public ResponseEntity<GroupDto> updateGroup(UUID id, GroupUpdateDto groupUpdate) {
    return ResponseEntity.ok(
        StudentDtos.group(update.update(CurrentUser.get().id(), id, groupUpdate)));
  }

  @Override
  public ResponseEntity<Void> deleteGroup(UUID id) {
    delete.delete(CurrentUser.get().id(), id);
    return ResponseEntity.noContent().build();
  }
}
