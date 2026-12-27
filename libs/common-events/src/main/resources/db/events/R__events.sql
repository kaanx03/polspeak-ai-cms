-- Events that were saved together with a change and still have to be sent, oldest first.
CREATE TABLE IF NOT EXISTS outbox_events (
    position  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_key VARCHAR(100) NOT NULL,
    envelope  TEXT         NOT NULL
);

-- The trace of the request that caused the event, in the W3C "traceparent" format.
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS trace_parent VARCHAR(55);

-- Events that were already handled, so that a repeated one has no second effect.
CREATE TABLE IF NOT EXISTS handled_events (
    event_id   UUID PRIMARY KEY,
    handled_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS handled_events_by_time ON handled_events (handled_at);
