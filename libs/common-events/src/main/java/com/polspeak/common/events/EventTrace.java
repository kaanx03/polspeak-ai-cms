package com.polspeak.common.events;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the trace of a request across the outbox. The event is sent later by another thread, which
 * would otherwise start a new trace.
 */
class EventTrace {

  private static final String HEADER = "traceparent";

  private final Tracer tracer;
  private final Propagator propagator;

  EventTrace(Tracer tracer, Propagator propagator) {
    this.tracer = tracer;
    this.propagator = propagator;
  }

  /** The trace that is running now, or nothing. */
  @Nullable String current() {
    var context = tracer.currentTraceContext().context();
    if (context == null) {
      return null;
    }
    var headers = new HashMap<String, String>();
    propagator.inject(context, headers, Map::put);
    return headers.get(HEADER);
  }

  /** Runs the sending as a part of the saved trace. */
  boolean continuing(@Nullable String saved, BooleanSupplier sending) {
    if (saved == null) {
      return sending.getAsBoolean();
    }
    Span span =
        propagator.extract(Map.of(HEADER, saved), Map::get).name("send from outbox").start();
    try (var _ = tracer.withSpan(span)) {
      return sending.getAsBoolean();
    } finally {
      span.end();
    }
  }
}
