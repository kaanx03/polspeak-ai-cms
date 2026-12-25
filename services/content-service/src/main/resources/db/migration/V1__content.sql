CREATE TABLE curriculum_topics (
    id          UUID PRIMARY KEY,
    owner_id    UUID                     NOT NULL,
    level       VARCHAR(2)               NOT NULL,
    category    VARCHAR(20)              NOT NULL,
    title       VARCHAR(200)             NOT NULL,
    description VARCHAR(2000)            NOT NULL,
    position    INTEGER                  NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX curriculum_topics_by_owner ON curriculum_topics (owner_id, level, position);

CREATE TABLE lessons (
    id            UUID PRIMARY KEY,
    owner_id      UUID                     NOT NULL,
    level         VARCHAR(2)               NOT NULL,
    title         VARCHAR(200)             NOT NULL,
    description   VARCHAR(2000)            NOT NULL,
    topic_id      UUID REFERENCES curriculum_topics (id) ON DELETE SET NULL,
    status        VARCHAR(10)              NOT NULL,
    origin        VARCHAR(10)              NOT NULL,
    position      INTEGER                  NOT NULL,
    source_job_id UUID UNIQUE,
    modules       JSONB                    NOT NULL,
    version       INTEGER                  NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX lessons_by_owner ON lessons (owner_id, level, position);
CREATE INDEX lessons_by_topic ON lessons (topic_id);

-- A copy of what classroom-service knows: who learns with whom, and which lessons are assigned.
CREATE TABLE learner (
    learner_id UUID PRIMARY KEY,
    owner_id   UUID NOT NULL,
    user_id    UUID
);

CREATE TABLE lesson_access (
    learner_id UUID NOT NULL,
    lesson_id  UUID NOT NULL,
    user_id    UUID,
    PRIMARY KEY (learner_id, lesson_id)
);

CREATE INDEX lesson_access_by_user ON lesson_access (user_id, lesson_id);
CREATE INDEX lesson_access_by_lesson ON lesson_access (lesson_id);
