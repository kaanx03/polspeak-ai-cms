package com.polspeak.ai.provider.domain;

import java.util.UUID;

/** Gives the model as one teacher may use it: within their budget, with a time limit. */
public interface LessonModels {

  LessonModel forTeacher(UUID teacher);
}
