package com.polspeak.user.account;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.user.api.UsersApi;
import com.polspeak.user.api.model.NewUserDto;
import com.polspeak.user.api.model.ProfileUpdateDto;
import com.polspeak.user.api.model.UserDto;
import com.polspeak.user.api.model.UserPageDto;
import com.polspeak.user.api.model.UserRoleDto;
import com.polspeak.user.api.model.UserStatusDto;
import com.polspeak.user.api.model.UserUpdateDto;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasRole('ADMIN')")
class UserController implements UsersApi {

  private final UserService users;

  UserController(UserService users) {
    this.users = users;
  }

  @Override
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<UserDto> updateProfile(ProfileUpdateDto update) {
    User user = users.rename(CurrentUser.get().id(), update.getDisplayName());
    return ResponseEntity.ok(UserMapper.toDto(user));
  }

  @Override
  public ResponseEntity<UserPageDto> listUsers(
      @Nullable UserRoleDto role, @Nullable UserStatusDto status, Integer page, Integer size) {
    var found = users.list(toRole(role), toStatus(status), page, size);
    return ResponseEntity.ok(
        new UserPageDto(
            found.map(UserMapper::toDto).getContent(), page, size, found.getTotalElements()));
  }

  @Override
  public ResponseEntity<UserDto> createUser(NewUserDto request) {
    User user =
        users.create(
            request.getEmail(),
            request.getPassword(),
            request.getDisplayName(),
            UserRole.valueOf(request.getRole().name()),
            UserStatus.ACTIVE);
    return ResponseEntity.status(HttpStatus.CREATED).body(UserMapper.toDto(user));
  }

  @Override
  public ResponseEntity<UserDto> getUser(UUID id) {
    return ResponseEntity.ok(UserMapper.toDto(users.get(id)));
  }

  @Override
  public ResponseEntity<UserDto> updateUser(UUID id, UserUpdateDto update) {
    User user =
        users.update(
            id, update.getDisplayName(), toRole(update.getRole()), toStatus(update.getStatus()));
    return ResponseEntity.ok(UserMapper.toDto(user));
  }

  @Override
  public ResponseEntity<Void> deleteUser(UUID id) {
    users.delete(id);
    return ResponseEntity.noContent().build();
  }

  private static @Nullable UserRole toRole(@Nullable UserRoleDto role) {
    return role == null ? null : UserRole.valueOf(role.name());
  }

  private static @Nullable UserStatus toStatus(@Nullable UserStatusDto status) {
    return status == null ? null : UserStatus.valueOf(status.name());
  }
}
