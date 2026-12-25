-- Who belongs to whom, copied from the events of classroom-service.
CREATE TABLE people (
    learner_id   UUID PRIMARY KEY,
    user_id      UUID, -- the login, if the student has one
    owner_id     UUID         NOT NULL,
    display_name VARCHAR(200) NOT NULL
);

CREATE INDEX people_by_owner ON people (owner_id);

CREATE TABLE notifications (
    id         UUID PRIMARY KEY,
    user_id    UUID                     NOT NULL, -- who is told
    learner_id UUID, -- the student it is about, so that it can be deleted with them
    type       VARCHAR(40)              NOT NULL,
    title      VARCHAR(200)             NOT NULL,
    text       VARCHAR(1000)            NOT NULL,
    link       VARCHAR(500)             NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    read_at    TIMESTAMP WITH TIME ZONE,
    version    INTEGER                  NOT NULL
);

CREATE INDEX notifications_by_user ON notifications (user_id, created_at);
CREATE INDEX notifications_by_learner ON notifications (learner_id);

-- One conversation per student, between the student and their teacher.
CREATE TABLE messages (
    id         UUID PRIMARY KEY,
    learner_id UUID                     NOT NULL,
    sender     VARCHAR(10)              NOT NULL,
    text       VARCHAR(4000)            NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    read_at    TIMESTAMP WITH TIME ZONE,
    version    INTEGER                  NOT NULL
);

CREATE INDEX messages_by_conversation ON messages (learner_id, created_at);
