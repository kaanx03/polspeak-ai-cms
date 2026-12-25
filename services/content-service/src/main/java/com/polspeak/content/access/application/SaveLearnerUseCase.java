package com.polspeak.content.access.application;

import com.polspeak.content.access.domain.Learner;
import com.polspeak.content.access.domain.LearnerRepository;
import com.polspeak.content.access.domain.LessonAccessRepository;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records a learner and the account they use now. */
@Service
public class SaveLearnerUseCase {

  private final LearnerRepository learners;
  private final LessonAccessRepository access;

  SaveLearnerUseCase(LearnerRepository learners, LessonAccessRepository access) {
    this.learners = learners;
    this.access = access;
  }

  @Transactional
  public void save(UUID learnerId, UUID ownerId, @Nullable UUID userId) {
    learners.save(new Learner(learnerId, ownerId, userId));
    access.changeAccount(learnerId, userId);
  }
}
