CREATE TABLE generation_jobs (
    id             UUID PRIMARY KEY,
    owner_id       UUID                     NOT NULL,
    level          VARCHAR(2)               NOT NULL,
    topic_id       UUID                     NOT NULL,
    topic_title    VARCHAR(200),
    length         VARCHAR(10)              NOT NULL,
    module_types   VARCHAR(200)             NOT NULL, -- comma separated
    note           VARCHAR(500),
    status         VARCHAR(12)              NOT NULL,
    step           VARCHAR(24)              NOT NULL,
    failure_reason VARCHAR(1000),
    lesson_id      UUID,
    attempts       INTEGER                  NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    deferred_since TIMESTAMP WITH TIME ZONE,
    next_try_at    TIMESTAMP WITH TIME ZONE,
    deferrals      INTEGER                  NOT NULL,
    version        INTEGER                  NOT NULL
);

CREATE INDEX generation_jobs_by_owner ON generation_jobs (owner_id, created_at DESC);
CREATE INDEX generation_jobs_open ON generation_jobs (status)
    WHERE status IN ('RUNNING', 'DEFERRED');

CREATE TABLE generation_attempts (
    id           UUID PRIMARY KEY,
    job_id       UUID                     NOT NULL REFERENCES generation_jobs (id) ON DELETE CASCADE,
    number       INTEGER                  NOT NULL,
    failed_check VARCHAR(12),
    reason       VARCHAR(1000),
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (job_id, number)
);

CREATE TABLE usage_records (
    id            UUID PRIMARY KEY,
    owner_id      UUID                     NOT NULL,
    job_id        UUID,
    provider      VARCHAR(40)              NOT NULL,
    model         VARCHAR(80)              NOT NULL,
    input_tokens  BIGINT                   NOT NULL,
    output_tokens BIGINT                   NOT NULL,
    units         BIGINT                   NOT NULL,
    duration_ms   BIGINT                   NOT NULL,
    result        VARCHAR(16)              NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX usage_records_by_owner ON usage_records (owner_id, created_at);
