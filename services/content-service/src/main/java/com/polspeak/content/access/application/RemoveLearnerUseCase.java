package com.polspeak.content.access.application;

import com.polspeak.content.access.domain.LearnerRepository;
import com.polspeak.content.access.domain.LessonAccessRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Forgets a deleted learner. */
@Service
public class RemoveLearnerUseCase {

  private final LearnerRepository learners;
  private final LessonAccessRepository access;

  RemoveLearnerUseCase(LearnerRepository learners, LessonAccessRepository access) {
    this.learners = learners;
    this.access = access;
  }

  @Transactional
  public void remove(UUID learnerId) {
    access.removeLearner(learnerId);
    learners.deleteById(learnerId);
  }
}
