package com.polspeak.notification.live;

import com.polspeak.common.events.BroadcastEventHandler;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.notification.events.Payload;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Every copy gets every push and serves the connections it holds. */
@Component
class LiveBroadcastHandler implements BroadcastEventHandler {

  private record Frame(String kind, JsonNode body) {}

  private final LiveConnections connections;
  private final JsonMapper json;

  LiveBroadcastHandler(LiveConnections connections, JsonMapper json) {
    this.connections = connections;
    this.json = json;
  }

  @Override
  public Set<String> types() {
    return Set.of("live.push");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    Payload data = Payload.of(event);
    var frame = new Frame(data.text("kind"), event.payload().get("body"));
    connections.send(data.id("user_id"), json.writeValueAsString(frame));
  }
}
