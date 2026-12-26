package com.polspeak.content.curriculum.domain;

import java.util.List;
import java.util.UUID;

/** Topics need each other in a circle, so none of them could be taught first. */
public class TopicCircleException extends RuntimeException {

  private final transient List<UUID> circle;

  public TopicCircleException(List<UUID> circle) {
    super("Topics need each other in a circle: " + circle);
    this.circle = List.copyOf(circle);
  }

  /** The topics on the circle; the first one is repeated at the end. */
  public List<UUID> circle() {
    return circle;
  }
}
