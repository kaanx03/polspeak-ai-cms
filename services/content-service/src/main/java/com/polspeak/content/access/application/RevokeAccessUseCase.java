package com.polspeak.content.access.application;

import com.polspeak.content.access.domain.LessonAccessId;
import com.polspeak.content.access.domain.LessonAccessRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Withdraws an assigned lesson. */
@Service
public class RevokeAccessUseCase {

  private final LessonAccessRepository access;

  RevokeAccessUseCase(LessonAccessRepository access) {
    this.access = access;
  }

  @Transactional
  public void revoke(UUID learnerId, UUID lessonId) {
    access.deleteById(new LessonAccessId(learnerId, lessonId));
  }
}
