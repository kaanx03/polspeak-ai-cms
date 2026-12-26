package com.polspeak.user.account;

import com.polspeak.user.api.model.UserDto;
import com.polspeak.user.api.model.UserRoleDto;
import com.polspeak.user.api.model.UserStatusDto;

public final class UserMapper {

  private UserMapper() {}

  public static UserDto toDto(User user) {
    return new UserDto(
        user.getId(),
        user.getEmail(),
        user.getDisplayName(),
        UserRoleDto.valueOf(user.getRole().name()),
        UserStatusDto.valueOf(user.getStatus().name()),
        user.getCreatedAt());
  }
}
