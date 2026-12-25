package com.polspeak.ai.budget.api;

import com.polspeak.ai.api.UsageApi;
import com.polspeak.ai.api.model.UsageDto;
import com.polspeak.ai.budget.application.GetUsageUseCase;
import com.polspeak.common.web.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasRole('TEACHER')")
class UsageController implements UsageApi {

  private final GetUsageUseCase usage;

  UsageController(GetUsageUseCase usage) {
    this.usage = usage;
  }

  @Override
  public ResponseEntity<UsageDto> getUsage() {
    var found = usage.get(CurrentUser.get().id());
    return ResponseEntity.ok(
        new UsageDto(found.capacity(), found.remaining(), found.percent(), found.renewsAt()));
  }
}
