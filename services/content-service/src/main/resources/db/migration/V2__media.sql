CREATE TABLE media_folders (
    id         UUID PRIMARY KEY,
    owner_id   UUID                     NOT NULL,
    name       VARCHAR(100)             NOT NULL,
    color      VARCHAR(40)              NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX media_folders_by_owner ON media_folders (owner_id, name);

-- A file with a learner is an attachment for this student. The others are the library.
CREATE TABLE media_files (
    id         UUID PRIMARY KEY,
    owner_id   UUID                     NOT NULL,
    learner_id UUID,
    folder_id  UUID REFERENCES media_folders (id) ON DELETE SET NULL,
    name       VARCHAR(255)             NOT NULL,
    media_type VARCHAR(100)             NOT NULL,
    kind       VARCHAR(10)              NOT NULL,
    size       BIGINT                   NOT NULL,
    pinned     BOOLEAN                  NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX media_files_by_owner ON media_files (owner_id, created_at);
CREATE INDEX media_files_by_learner ON media_files (learner_id);
CREATE INDEX media_files_by_folder ON media_files (folder_id);
