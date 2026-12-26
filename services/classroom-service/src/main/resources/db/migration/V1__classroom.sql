CREATE TABLE student_groups (
    id              UUID PRIMARY KEY,
    owner_id        UUID                     NOT NULL,
    name            VARCHAR(100)             NOT NULL,
    level           VARCHAR(2)               NOT NULL,
    color           VARCHAR(40)              NOT NULL,
    description     VARCHAR(1000),
    notes           VARCHAR(5000),
    recurring_day   VARCHAR(9),
    recurring_start TIME,
    recurring_end   TIME,
    recurring_zone  VARCHAR(64),
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    version         INTEGER                  NOT NULL
);
CREATE INDEX student_groups_by_owner ON student_groups (owner_id);

CREATE TABLE students (
    id              UUID PRIMARY KEY,
    owner_id        UUID                     NOT NULL,
    name            VARCHAR(100)             NOT NULL,
    initials        VARCHAR(4)               NOT NULL,
    color           VARCHAR(40)              NOT NULL,
    level           VARCHAR(2)               NOT NULL,
    status          VARCHAR(10)              NOT NULL,
    group_id        UUID REFERENCES student_groups (id),
    email           VARCHAR(254),
    phone           VARCHAR(40),
    parent_name     VARCHAR(100),
    parent_email    VARCHAR(254),
    parent_phone    VARCHAR(40),
    notes           VARCHAR(5000),
    recurring_day   VARCHAR(9),
    recurring_start TIME,
    recurring_end   TIME,
    recurring_zone  VARCHAR(64),
    topics_covered  JSONB                    NOT NULL,
    custom_topics   JSONB                    NOT NULL,
    user_id         UUID UNIQUE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    version         INTEGER                  NOT NULL
);
CREATE INDEX students_by_owner ON students (owner_id);
CREATE INDEX students_by_group ON students (group_id);

CREATE TABLE scheduled_lessons (
    id           UUID PRIMARY KEY,
    owner_id     UUID                     NOT NULL,
    student_id   UUID REFERENCES students (id),
    group_id     UUID REFERENCES student_groups (id),
    title        VARCHAR(200)             NOT NULL,
    notes        VARCHAR(5000),
    first_date   DATE                     NOT NULL,
    start_time   TIME                     NOT NULL,
    end_time     TIME                     NOT NULL,
    time_zone    VARCHAR(64)              NOT NULL,
    lesson_type  VARCHAR(10)              NOT NULL,
    repeat_rule  VARCHAR(10)              NOT NULL,
    repeat_until DATE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    version      INTEGER                  NOT NULL,
    CHECK ((student_id IS NULL) <> (group_id IS NULL))
);
CREATE INDEX scheduled_lessons_by_owner ON scheduled_lessons (owner_id, first_date);

-- lesson_id has no reference: a lesson from a weekly profile time is not stored.
CREATE TABLE lesson_history (
    id         UUID PRIMARY KEY,
    owner_id   UUID                     NOT NULL,
    student_id UUID REFERENCES students (id),
    group_id   UUID REFERENCES student_groups (id),
    lesson_id  UUID,
    held_on    DATE                     NOT NULL,
    topic      VARCHAR(200)             NOT NULL,
    start_time TIME,
    end_time   TIME,
    duration   INTEGER                  NOT NULL,
    notes      VARCHAR(5000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version    INTEGER                  NOT NULL,
    UNIQUE (lesson_id, held_on),
    CHECK ((student_id IS NULL) <> (group_id IS NULL))
);
CREATE INDEX lesson_history_by_owner ON lesson_history (owner_id, held_on);

CREATE TABLE homework (
    id                UUID PRIMARY KEY,
    owner_id          UUID                     NOT NULL,
    student_id        UUID                     NOT NULL REFERENCES students (id),
    title             VARCHAR(200)             NOT NULL,
    description       VARCHAR(5000),
    homework_type     VARCHAR(10)              NOT NULL,
    teacher_files     JSONB                    NOT NULL,
    teacher_links     JSONB                    NOT NULL,
    lesson_content_id UUID,
    due_date          DATE,
    status            VARCHAR(10)              NOT NULL,
    student_files     JSONB                    NOT NULL,
    student_note      VARCHAR(5000),
    grade             VARCHAR(20),
    submitted_at      TIMESTAMP WITH TIME ZONE,
    reminder_sent_at  TIMESTAMP WITH TIME ZONE,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    version           INTEGER                  NOT NULL
);
CREATE INDEX homework_by_owner ON homework (owner_id, created_at);
CREATE INDEX homework_by_student ON homework (student_id, created_at);
CREATE INDEX homework_due ON homework (due_date) WHERE status = 'PENDING' AND reminder_sent_at IS NULL;

CREATE TABLE lesson_assignments (
    id           UUID PRIMARY KEY,
    owner_id     UUID                     NOT NULL,
    student_id   UUID                     NOT NULL REFERENCES students (id),
    lesson_id    UUID                     NOT NULL,
    lesson_title VARCHAR(300)             NOT NULL,
    shared_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    available    BOOLEAN                  NOT NULL,
    version      INTEGER                  NOT NULL,
    UNIQUE (student_id, lesson_id)
);
CREATE INDEX lesson_assignments_by_owner ON lesson_assignments (owner_id, shared_at);
CREATE INDEX lesson_assignments_by_lesson ON lesson_assignments (lesson_id);

CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP    NOT NULL,
    locked_at  TIMESTAMP    NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
