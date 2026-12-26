package com.polspeak.ai.generation.infrastructure;

import com.polspeak.ai.generation.application.RunGenerationUseCase;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** The worker. It is slow, so it runs without a transaction and copes with a repeated event. */
@Component
class GenerationRequestedHandler implements EventHandler {

  private final RunGenerationUseCase run;

  GenerationRequestedHandler(RunGenerationUseCase run) {
    this.run = run;
  }

  @Override
  public Set<String> types() {
    return Set.of("generation.requested");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    run.run(UUID.fromString(event.payload().get("job_id").asString()));
  }

  @Override
  public boolean inTransaction() {
    return false;
  }
}
