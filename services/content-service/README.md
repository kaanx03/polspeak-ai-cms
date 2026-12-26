# content-service

The curriculum, lessons and their versions, uploaded files, search, and who may open which of them. The API is described in [openapi.yaml](contracts/openapi.yaml).

| | |
|---|---|
| Port | 8082 |
| Health | http://localhost:8082/actuator/health |
| Metrics, for signed-in users | http://localhost:8082/actuator/metrics, cache hits and misses under `cache.gets` |
| Database | PostgreSQL, schema `content` |
| Redis | Cache of single lessons and of the topic list of each teacher |
| Events sent | `polspeak.lesson-events` |
| Events read | `polspeak.lesson-events`, `polspeak.classroom-events`, `polspeak.generation-events`, `polspeak.conversation-events` |
| Files | A folder that all copies share |

## Run it

From the root of the repository:

```bash
infra/create-env.sh                        # once: creates .env with random secrets
docker compose -f compose.yaml -f compose.dev.yaml up -d --wait postgres redis kafka
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/content-service bootRun
```

Requests need a token of [user-service](../user-service/README.md). With `DEMO_DATA=true` the first start adds a curriculum from A1 to C2 and six sample lessons for the demonstration teacher.

## Lessons

- A lesson is a list of modules of 19 types, stored as one JSON document.
- A **draft** only has to be well formed: unique ids, gaps that match their `{{1}}` placeholders and have answers, at most one correct quiz option, allowed addresses, no HTML.
- A **published** lesson also has to be complete, and stays so when it is saved.
- A refused lesson gets 422. `detail` names the first module at fault and `errors` lists all of them.
- A save names the version it is based on; an outdated one gets 409.
- Embedded pages come only from the site of their module type, over https. Links and files may be on any https address; files may also be uploaded ones (`/api/v1/media/`).
- A student reads only lessons that are published and assigned to them. Everything else is 404.

Who is assigned what comes from the events of classroom-service. If Redis is down, everything is read from the database.

## Files

- Pictures, recordings, videos, PDF, Word, Excel, PowerPoint and plain text up to 100 MB. A larger file gets 413.
- The content decides about the type, not the name or what the browser says. Other types get 415.
- A file is stored under its id, so no name a person types becomes part of a path.
- Without `learner_id` an upload goes to the library of the teacher. With it, and always for a student, it is an attachment that only this student and the teacher can open.
- A student can also open the files of published lessons that are assigned to them.
- A `Range` header gets a part of a file, so that a player can jump in a recording.
- `/media/files/{id}/lessons` lists the lessons that use a file. Deleting it is still allowed.
- Attachments are deleted with their homework, conversation or student. Files of the library stay.

## Versions and archive

- Every save that changes the content of a lesson adds a version. Publishing does not.
- The comparison finds the blocks that were added, removed, moved or changed, and in them the changed words. It follows Myers' algorithm. Above `polspeak.comparison.most-changes` changed words a text counts as replaced.
- For a generated lesson it also gives the share of the words of the AI draft that is left.
- Lessons that are older than the version history start with their present state as version 1.
- An archived lesson leaves the lists, the search and its students. Restored, it is a draft and has to be shared again.

## Order of topics

- A topic can have prerequisites. A change that would close a circle gets 422, and the answer names the topics.
- `/curriculum/topics/next` suggests the first topic, by level and position, that is not covered although all its prerequisites are.
- `/curriculum/topics/without-lesson` lists topics that still need a lesson.

## Search

- The index is in memory, one for each teacher, and is built from the database before the service reports itself ready. See [ADR 0014](../../docs/adr/0014-own-search-index.md).
- Ranking is BM25 over the stems of the words. A word in the title counts three times.
- Near-duplicates are found with MinHash and compared exactly. The limit is 0.6, the share of three-word sequences that two lessons have in common.
- `/search` is for teachers. ai-service asks `/internal/lessons/similar` and `/internal/lessons/duplicates`.
- [labelled-queries.json](src/test/resources/search/labelled-queries.json) holds queries with the lessons that fit, to measure the ranking.

The settings are under `polspeak.search` in [application.yml](src/main/resources/application.yml).

## Settings

| Variable | Meaning |
|---|---|
| `CONTENT_DB_PASSWORD` | Password of the database user `content` |
| `POSTGRES_HOST`, `POSTGRES_PORT` | Database, by default `localhost:5432` |
| `REDIS_HOST`, `REDIS_PORT` | Cache, by default `localhost:6379` |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka, by default `localhost:9092` |
| `JWKS_URI` | Public key of user-service |
| `FILES_FOLDER` | Folder of the uploaded files, by default `data/files` in the folder of the service |
| `DEMO_DATA` | `true` adds the demonstration data once, and three sample files whenever the library is empty |

## Tests

```bash
./gradlew -p services/content-service test              # rules, nothing else needed
./gradlew -p services/content-service integrationTest   # PostgreSQL and Redis through Testcontainers
./gradlew -p services/content-service contractTest     # answers to other services, as in contracts/http
```

The same requests with checks and error cases are in the [Bruno collection](../../bruno/content-service). They need a `teacher_token` and a `student_token`.
