package com.polspeak.content.access.application;

import com.polspeak.content.access.domain.Learner;
import com.polspeak.content.access.domain.LearnerRepository;
import com.polspeak.content.access.domain.LessonAccess;
import com.polspeak.content.access.domain.LessonAccessRepository;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lets a learner open an assigned lesson. */
@Service
public class GrantAccessUseCase {

  private final LearnerRepository learners;
  private final LessonAccessRepository access;

  GrantAccessUseCase(LearnerRepository learners, LessonAccessRepository access) {
    this.learners = learners;
    this.access = access;
  }

  @Transactional
  public void grant(UUID learnerId, UUID lessonId, @Nullable UUID userId) {
    UUID account =
        userId != null ? userId : learners.findById(learnerId).map(Learner::userId).orElse(null);
    access.save(new LessonAccess(learnerId, lessonId, account));
  }
}
