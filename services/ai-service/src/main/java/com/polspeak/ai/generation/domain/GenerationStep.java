package com.polspeak.ai.generation.domain;

/** Where a job is, for the progress shown to the teacher. */
public enum GenerationStep {
  WAITING,
  COLLECTING_CONTEXT,
  GENERATING,
  CHECKING_STRUCTURE,
  CHECKING_SAFETY,
  CHECKING_LEVEL,
  CHECKING_SIMILARITY,
  SAVING,
  FINISHED
}
