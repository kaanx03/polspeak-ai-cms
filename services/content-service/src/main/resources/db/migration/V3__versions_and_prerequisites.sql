-- Every saved state of the content of a lesson, numbered from 1.
CREATE TABLE lesson_versions (
    id          UUID PRIMARY KEY,
    lesson_id   UUID                     NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    number      INTEGER                  NOT NULL,
    ai_draft    BOOLEAN                  NOT NULL,
    level       VARCHAR(2)               NOT NULL,
    title       VARCHAR(200)             NOT NULL,
    description VARCHAR(2000)            NOT NULL,
    topic_id    UUID,
    modules     JSONB                    NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (lesson_id, number)
);

-- Lessons from before start with their present state. It is the AI draft only if nobody changed it.
INSERT INTO lesson_versions (id, lesson_id, number, ai_draft, level, title, description, topic_id, modules, created_at)
SELECT gen_random_uuid(), id, 1, origin = 'AI' AND version = 0, level, title, description, topic_id, modules, updated_at
FROM lessons;

CREATE TABLE topic_prerequisites (
    topic_id        UUID NOT NULL REFERENCES curriculum_topics (id) ON DELETE CASCADE,
    prerequisite_id UUID NOT NULL REFERENCES curriculum_topics (id) ON DELETE CASCADE,
    PRIMARY KEY (topic_id, prerequisite_id)
);

CREATE INDEX topic_prerequisites_by_prerequisite ON topic_prerequisites (prerequisite_id);
