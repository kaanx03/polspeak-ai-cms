package com.polspeak.content.curriculum.application;

import java.util.UUID;

/** Reads the topics of an owner, from a cache where possible. */
public interface TopicCatalog {

  TopicList ofOwner(UUID ownerId);
}
