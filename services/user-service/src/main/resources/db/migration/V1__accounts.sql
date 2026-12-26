CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(254)             NOT NULL UNIQUE, -- lower case
    password_hash   VARCHAR(200)             NOT NULL,
    display_name    VARCHAR(100)             NOT NULL,
    role            VARCHAR(20)              NOT NULL,
    status          VARCHAR(20)              NOT NULL,
    session_version INTEGER                  NOT NULL, -- a higher number ends all earlier sessions
    learner_id      UUID UNIQUE, -- the student profile in classroom-service
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    version         INTEGER                  NOT NULL
);

CREATE TABLE invite_codes (
    code       VARCHAR(40) PRIMARY KEY,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    used_by    UUID UNIQUE REFERENCES users (id) ON DELETE SET NULL,
    used_at    TIMESTAMP WITH TIME ZONE,
    version    INTEGER                  NOT NULL
);
