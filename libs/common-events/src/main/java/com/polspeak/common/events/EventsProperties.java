package com.polspeak.common.events;

import java.time.Duration;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Which topics a service writes and reads.
 *
 * @param enabled {@code false} only writes events to the log, for running without Kafka
 * @param topic the topic of this service, or nothing if it sends no events
 * @param listenTo topics whose events are handled
 * @param retries attempts after the first one, with growing pauses
 * @param firstPause pause before the first repeated attempt
 */
@ConfigurationProperties("polspeak.events")
public record EventsProperties(
    @DefaultValue("true") boolean enabled,
    @Nullable String topic,
    @DefaultValue List<String> listenTo,
    @DefaultValue("4") int retries,
    @DefaultValue("1s") Duration firstPause) {}
